package pl.lodz.p.io.backend.event.management.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.lodz.p.io.backend.common.ForbiddenException;
import pl.lodz.p.io.backend.common.NotFoundException;
import pl.lodz.p.io.backend.event.management.dto.request.*;
import pl.lodz.p.io.backend.event.management.entity.EventEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermTicketTypeEntity;
import pl.lodz.p.io.backend.event.management.entity.UserRoleInEventEntity;
import pl.lodz.p.io.backend.event.management.exception.EventNotFoundException;
import pl.lodz.p.io.backend.event.management.exception.EventTermNotFoundException;
import pl.lodz.p.io.backend.event.management.exception.HelperConflictException;
import pl.lodz.p.io.backend.event.management.exception.InvalidEventDataException;
import pl.lodz.p.io.backend.event.management.exception.InvalidEventStateException;
import pl.lodz.p.io.backend.event.management.exception.MinimumTermRequiredException;
import pl.lodz.p.io.backend.event.management.exception.TermLimitExceededException;
import pl.lodz.p.io.backend.event.management.exception.TicketTypeInUseException;
import pl.lodz.p.io.backend.event.management.exception.TicketTypeNotFoundException;
import pl.lodz.p.io.backend.event.management.model.EventStatus;
import pl.lodz.p.io.backend.event.management.model.RoleInEvent;
import pl.lodz.p.io.backend.event.management.repository.*;
import pl.lodz.p.io.backend.event.management.service.EventManager;
import pl.lodz.p.io.backend.event.management.service.EventTagService;
import pl.lodz.p.io.backend.event.ticket.service.EventTicketService;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.identity_provider.service.UserService;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EventManagerImpl implements EventManager {

    private static final int MAX_TERMS_PER_EVENT = 50;
    private static final int MAX_EVENT_NAME_LENGTH = 255;
    private static final int MAX_EVENT_DESCRIPTION_LENGTH = 10000;
    private static final int MAX_TERM_NAME_LENGTH = 255;
    private static final int MAX_TERM_DESCRIPTION_LENGTH = 5000;
    private static final int MAX_TERM_LOCATION_LENGTH = 255;
    private static final int MAX_TICKET_TYPE_NAME_LENGTH = 255;

    private final EventEntityRepository eventRepository;
    private final EventTermEntityRepository eventTermRepository;
    private final EventTermTicketTypeEntityRepository ticketTypeRepository;
    private final UserRoleInEventEntityRepository userRoleInEventRepository;
    private final EventTagEntityRepository eventTagRepository;
    private final EventTagService eventTagService;
    private final EventAccessValidator accessValidator;
    private final UserService userService;
    private final EventTicketService eventTicketService;
    private final Clock clock;

    @Override
    @Transactional
    public EventEntity createEvent(CreateEventRequest request) {
        UserEntity actor = accessValidator.requireAuthenticatedUser();
        if (request == null) {
            throw new InvalidEventDataException("Create event request must not be null");
        }
        String normalizedName = validateEventName(request.name());
        String description = validateEventDescription(request.description());

        EventEntity event = EventEntity.builder()
                .name(normalizedName)
                .description(description)
                .status(EventStatus.DRAFT)
                .build();
        EventEntity savedEvent = eventRepository.save(event);

        assignRole(savedEvent, actor, RoleInEvent.ORGANIZER);
        assignRole(savedEvent, actor, RoleInEvent.EMPLOYEE);

        boolean hasTagIds = request.tagIds() != null && !request.tagIds().isEmpty();
        boolean hasNewTagNames = request.newTagNames() != null && !request.newTagNames().isEmpty();
        if (hasTagIds || hasNewTagNames) {
            eventTagService.assignTagsToEvent(savedEvent.getId(), request.tagIds(), request.newTagNames());
        }

        return savedEvent;
    }

    @Override
    @Transactional
    public EventEntity updateEvent(UUID eventId, UpdateEventRequest request) {
        accessValidator.requireAuthenticatedUser();
        if (request == null) {
            throw new InvalidEventDataException("Update event request must not be null");
        }
        EventEntity event = findEventOrThrow(eventId);
        accessValidator.requireOrganizer(event);

        requireEditableEventStatus(event);

        if (request.name() != null) {
            event.setName(validateEventName(request.name()));
        }
        if (request.description() != null) {
            event.setDescription(validateEventDescription(request.description()));
        }

        return eventRepository.save(event);
    }

    @Override
    @Transactional
    public void deleteEvent(UUID eventId) {
        accessValidator.requireAuthenticatedUser();
        EventEntity event = findEventOrThrow(eventId);
        accessValidator.requireOrganizer(event);

        List<EventTermEntity> terms = eventTermRepository.findAllByEventId(eventId);
        for (EventTermEntity term : terms) {
            validateTermHasNoDependencies(term, "event");
        }

        eventTagRepository.deleteAllByEventId(eventId);
        eventTagRepository.flush();
        eventRepository.delete(event);
    }

    @Override
    @Transactional(readOnly = true)
    public EventEntity getEventDetails(UUID eventId) {
        EventEntity event = findEventOrThrow(eventId);
        accessValidator.requireCanViewEvent(event);
        return event;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventEntity> getOrganizerEvents(boolean includeArchived) {
        UserEntity actor = accessValidator.requireAuthenticatedUser();
        List<EventEntity> events = eventRepository.findAllByUserIdAndRole(actor.getId(), RoleInEvent.ORGANIZER);
        if (includeArchived) {
            return events;
        }
        return events.stream()
                .filter(event -> event.getStatus() != EventStatus.ARCHIVED)
                .toList();
    }

    @Override
    @Transactional
    public EventEntity changeEventState(UUID eventId, ChangeEventStateRequest request) {
        UserEntity actor = accessValidator.requireAuthenticatedUser();
        if (request == null || request.status() == null) {
            throw new InvalidEventDataException("Target event status is required");
        }

        EventEntity event = findEventOrThrow(eventId);
        EventStatus current = event.getStatus();
        EventStatus target = request.status();

        if (current == EventStatus.DRAFT && target == EventStatus.PUBLISHED) {
            accessValidator.requireOrganizer(event);
            validateReadyForPublication(eventId);
            event.setStatus(EventStatus.PUBLISHED);
            return eventRepository.save(event);
        }

        if ((current == EventStatus.DRAFT || current == EventStatus.PUBLISHED) && target == EventStatus.CANCELLED) {
            accessValidator.requireOrganizer(event);
            event.setStatus(EventStatus.CANCELLED);
            return eventRepository.save(event);
        }

        if (current == EventStatus.PUBLISHED && target == EventStatus.DRAFT) {
            accessValidator.requireAdmin();
            event.setStatus(EventStatus.DRAFT);
            return eventRepository.save(event);
        }

        if (current == EventStatus.PUBLISHED && target == EventStatus.ARCHIVED) {
            accessValidator.requireOrganizer(event);
            validateAllTermsEnded(eventId);
            event.setStatus(EventStatus.ARCHIVED);
            return eventRepository.save(event);
        }

        if (current == EventStatus.ARCHIVED && target == EventStatus.PUBLISHED) {
            accessValidator.requireOrganizer(event);
            event.setStatus(EventStatus.PUBLISHED);
            return eventRepository.save(event);
        }

        if (!accessValidator.isCurrentUserAdmin() && !accessValidator.isOrganizer(eventId, actor.getId())) {
            throw new ForbiddenException("You do not have permission to change the state of this event");
        }
        throw new InvalidEventStateException("Invalid event status transition from " + current + " to " + target);
    }

    @Override
    @Transactional
    public EventTermEntity addEventTerm(UUID eventId, CreateEventTermRequest request) {
        accessValidator.requireAuthenticatedUser();
        if (request == null) {
            throw new InvalidEventDataException("Create event term request must not be null");
        }
        EventEntity event = findEventOrThrow(eventId);
        accessValidator.requireOrganizer(event);
        requireEditableEventStatus(event);

        if (eventTermRepository.countByEventId(eventId) >= MAX_TERMS_PER_EVENT) {
            throw new TermLimitExceededException("Event cannot have more than " + MAX_TERMS_PER_EVENT + " terms");
        }

        String normalizedName = validateRequiredText(request.name(), MAX_TERM_NAME_LENGTH, "Term name");
        String description = validateOptionalText(request.description(), MAX_TERM_DESCRIPTION_LENGTH, "Term description");
        String normalizedLocation = validateRequiredText(request.location(), MAX_TERM_LOCATION_LENGTH, "Term location");
        accessValidator.validateTermDates(request.start(), request.end(), request.registrationEnd());
        validateSeatLimit(request.seatLimit());

        List<CreateTicketTypeRequest> ticketTypeRequests = request.ticketTypes() != null ? request.ticketTypes() : List.of();
        if (event.getStatus() == EventStatus.PUBLISHED && ticketTypeRequests.isEmpty()) {
            throw new InvalidEventDataException("Published event term must define at least one ticket type");
        }
        List<ValidatedTicketType> validatedTicketTypes = validateTicketTypeRequests(ticketTypeRequests);

        EventTermEntity term = EventTermEntity.builder()
                .event(event)
                .name(normalizedName)
                .description(description)
                .location(normalizedLocation)
                .start(request.start())
                .end(request.end())
                .seatLimit(request.seatLimit())
                .registrationEnd(request.registrationEnd())
                .build();
        EventTermEntity savedTerm = eventTermRepository.save(term);
        addTermToEvent(event, savedTerm);

        for (ValidatedTicketType ticketTypeData : validatedTicketTypes) {
            EventTermTicketTypeEntity ticketType = EventTermTicketTypeEntity.builder()
                    .eventTerm(savedTerm)
                    .name(ticketTypeData.name())
                    .price(ticketTypeData.price())
                    .available(true)
                    .build();
            EventTermTicketTypeEntity savedTicketType = ticketTypeRepository.save(ticketType);
            addTicketTypeToTerm(savedTerm, savedTicketType);
        }

        return savedTerm;
    }

    @Override
    @Transactional
    public EventTermEntity updateEventTerm(UUID termId, UpdateEventTermRequest request) {
        accessValidator.requireAuthenticatedUser();
        if (request == null) {
            throw new InvalidEventDataException("Update event term request must not be null");
        }
        EventTermEntity term = findTermOrThrow(termId);
        EventEntity event = term.getEvent();
        accessValidator.requireOrganizer(event);
        requireEditableEventStatus(event);

        String newName = request.name() != null
                ? validateRequiredText(request.name(), MAX_TERM_NAME_LENGTH, "Term name")
                : null;
        String newDescription = request.description() != null
                ? validateOptionalText(request.description(), MAX_TERM_DESCRIPTION_LENGTH, "Term description")
                : null;
        String newLocation = request.location() != null
                ? validateRequiredText(request.location(), MAX_TERM_LOCATION_LENGTH, "Term location")
                : null;
        if (request.seatLimit() != null) {
            validateSeatLimit(request.seatLimit());
        }

        boolean datesChanged = request.start() != null || request.end() != null || request.registrationEnd() != null;
        if (datesChanged) {
            LocalDateTime effectiveStart = request.start() != null ? request.start() : term.getStart();
            LocalDateTime effectiveEnd = request.end() != null ? request.end() : term.getEnd();
            LocalDateTime effectiveRegistrationEnd = request.registrationEnd() != null
                    ? request.registrationEnd()
                    : term.getRegistrationEnd();
            accessValidator.validateTermDates(effectiveStart, effectiveEnd, effectiveRegistrationEnd);
        }

        if (newName != null) {
            term.setName(newName);
        }
        if (newDescription != null) {
            term.setDescription(newDescription);
        }
        if (newLocation != null) {
            term.setLocation(newLocation);
        }
        if (request.start() != null) {
            term.setStart(request.start());
        }
        if (request.end() != null) {
            term.setEnd(request.end());
        }
        if (request.seatLimit() != null) {
            term.setSeatLimit(request.seatLimit());
        }
        if (request.registrationEnd() != null) {
            term.setRegistrationEnd(request.registrationEnd());
        }

        return eventTermRepository.save(term);
    }

    @Override
    @Transactional
    public void deleteEventTerm(UUID termId) {
        accessValidator.requireAuthenticatedUser();
        EventTermEntity term = findTermOrThrow(termId);
        EventEntity event = term.getEvent();
        accessValidator.requireOrganizer(event);
        requireEditableEventStatus(event);

        if (event.getStatus() == EventStatus.PUBLISHED && eventTermRepository.countByEventId(event.getId()) <= 1) {
            throw new MinimumTermRequiredException("Published event must have at least one term");
        }
        validateTermHasNoDependencies(term, "event term");

        if (event.getTerms() != null) {
            event.getTerms().remove(term);
        }
        eventTermRepository.delete(term);
    }

    @Override
    @Transactional(readOnly = true)
    public EventTermEntity getEventTermDetails(UUID termId) {
        EventTermEntity term = findTermOrThrow(termId);
        accessValidator.requireCanViewEvent(term.getEvent());
        return term;
    }

    @Override
    @Transactional
    public EventTermTicketTypeEntity addTicketType(UUID termId, CreateTicketTypeRequest request) {
        accessValidator.requireAuthenticatedUser();
        if (request == null) {
            throw new InvalidEventDataException("Create ticket type request must not be null");
        }
        EventTermEntity term = findTermOrThrow(termId);
        EventEntity event = term.getEvent();
        accessValidator.requireOrganizer(event);
        requireEditableEventStatus(event);

        String normalizedName = validateRequiredText(request.name(), MAX_TICKET_TYPE_NAME_LENGTH, "Ticket type name");
        accessValidator.validateTicketPrice(request.price());

        EventTermTicketTypeEntity ticketType = EventTermTicketTypeEntity.builder()
                .eventTerm(term)
                .name(normalizedName)
                .price(request.price())
                .available(true)
                .build();
        EventTermTicketTypeEntity savedTicketType = ticketTypeRepository.save(ticketType);
        addTicketTypeToTerm(term, savedTicketType);
        return savedTicketType;
    }

    @Override
    @Transactional
    public EventTermTicketTypeEntity updateTicketType(UUID ticketTypeId, UpdateTicketTypeRequest request) {
        accessValidator.requireAuthenticatedUser();
        if (request == null) {
            throw new InvalidEventDataException("Update ticket type request must not be null");
        }
        EventTermTicketTypeEntity ticketType = findTicketTypeOrThrow(ticketTypeId);
        EventEntity event = ticketType.getEventTerm().getEvent();
        accessValidator.requireOrganizer(event);
        requireEditableEventStatus(event);

        if (eventTicketService.hasIssuedTicketsForType(ticketTypeId)) {
            throw new TicketTypeInUseException(ticketTypeId);
        }

        String newName = request.name() != null
                ? validateRequiredText(request.name(), MAX_TICKET_TYPE_NAME_LENGTH, "Ticket type name")
                : null;
        if (request.price() != null) {
            accessValidator.validateTicketPrice(request.price());
        }

        if (newName != null) {
            ticketType.setName(newName);
        }
        if (request.price() != null) {
            ticketType.setPrice(request.price());
        }

        return ticketTypeRepository.save(ticketType);
    }

    @Override
    @Transactional
    public EventTermTicketTypeEntity disableTicketType(UUID ticketTypeId) {
        accessValidator.requireAuthenticatedUser();
        EventTermTicketTypeEntity ticketType = findTicketTypeOrThrow(ticketTypeId);
        EventEntity event = ticketType.getEventTerm().getEvent();
        accessValidator.requireOrganizer(event);
        requireEditableEventStatus(event);

        ticketType.setAvailable(false);
        return ticketTypeRepository.save(ticketType);
    }

    @Override
    @Transactional
    public void deleteTicketType(UUID ticketTypeId) {
        accessValidator.requireAuthenticatedUser();
        EventTermTicketTypeEntity ticketType = findTicketTypeOrThrow(ticketTypeId);
        EventTermEntity term = ticketType.getEventTerm();
        EventEntity event = term.getEvent();
        accessValidator.requireOrganizer(event);
        requireEditableEventStatus(event);

        if (eventTicketService.hasIssuedTicketsForType(ticketTypeId)) {
            throw new TicketTypeInUseException(ticketTypeId);
        }
        if (event.getStatus() == EventStatus.PUBLISHED && ticketTypeRepository.countByEventTermId(term.getId()) <= 1) {
            throw new InvalidEventStateException("Published event term must have at least one ticket type");
        }

        if (term.getTicketTypes() != null) {
            term.getTicketTypes().remove(ticketType);
        }
        ticketTypeRepository.delete(ticketType);
    }

    @Override
    @Transactional
    public UserRoleInEventEntity addHelper(UUID eventId, UUID userId) {
        accessValidator.requireAuthenticatedUser();
        if (userId == null) {
            throw new InvalidEventDataException("Helper user id is required");
        }
        EventEntity event = findEventOrThrow(eventId);
        accessValidator.requireOrganizer(event);

        UserEntity helperUser = userService.getById(userId);
        if (userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, userId, RoleInEvent.EMPLOYEE)) {
            throw new HelperConflictException("User is already assigned as a helper for this event");
        }

        return assignRole(event, helperUser, RoleInEvent.EMPLOYEE);
    }

    @Override
    @Transactional
    public void removeHelper(UUID eventId, UUID userId) {
        accessValidator.requireAuthenticatedUser();
        if (userId == null) {
            throw new InvalidEventDataException("Helper user id is required");
        }
        EventEntity event = findEventOrThrow(eventId);
        accessValidator.requireOrganizer(event);

        UserRoleInEventEntity helperRole = userRoleInEventRepository
                .findByEventIdAndUserIdAndRole(eventId, userId, RoleInEvent.EMPLOYEE)
                .orElseThrow(() -> new NotFoundException("Helper with user id " + userId + " not found for event " + eventId));

        if (event.getUserRoles() != null) {
            event.getUserRoles().remove(helperRole);
        }
        userRoleInEventRepository.delete(helperRole);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserRoleInEventEntity> getHelpers(UUID eventId) {
        accessValidator.requireAuthenticatedUser();
        EventEntity event = findEventOrThrow(eventId);
        accessValidator.requireCanViewHelpers(event);
        return userRoleInEventRepository.findAllByEventIdAndRole(eventId, RoleInEvent.EMPLOYEE);
    }

    private EventEntity findEventOrThrow(UUID eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId));
    }

    private EventTermEntity findTermOrThrow(UUID termId) {
        return eventTermRepository.findById(termId)
                .orElseThrow(() -> new EventTermNotFoundException(termId));
    }

    private EventTermTicketTypeEntity findTicketTypeOrThrow(UUID ticketTypeId) {
        return ticketTypeRepository.findById(ticketTypeId)
                .orElseThrow(() -> new TicketTypeNotFoundException(ticketTypeId));
    }

    private void requireEditableEventStatus(EventEntity event) {
        if (event.getStatus() == EventStatus.CANCELLED || event.getStatus() == EventStatus.ARCHIVED) {
            throw new InvalidEventStateException("Cannot edit event in status " + event.getStatus());
        }
    }

    private void validateTermHasNoDependencies(EventTermEntity term, String targetLabel) {
        if (term.getRegistrations() != null && !term.getRegistrations().isEmpty()) {
            throw new InvalidEventStateException("Cannot delete " + targetLabel + " that has registrations");
        }
        if (term.getAttendanceCheckSessions() != null && !term.getAttendanceCheckSessions().isEmpty()) {
            throw new InvalidEventStateException("Cannot delete " + targetLabel + " that has attendance check sessions");
        }
        if (term.getEventTermScheduleEntries() != null && !term.getEventTermScheduleEntries().isEmpty()) {
            throw new InvalidEventStateException("Cannot delete " + targetLabel + " that has schedule entries");
        }
    }

    private void validateReadyForPublication(UUID eventId) {
        List<EventTermEntity> terms = eventTermRepository.findAllByEventId(eventId);
        if (terms.isEmpty()) {
            throw new InvalidEventStateException("Cannot publish event without at least one term");
        }
        for (EventTermEntity term : terms) {
            accessValidator.validateTermDates(term.getStart(), term.getEnd(), term.getRegistrationEnd());
            List<EventTermTicketTypeEntity> ticketTypes = ticketTypeRepository.findAllByEventTermId(term.getId());
            if (ticketTypes.isEmpty()) {
                throw new InvalidEventStateException("Cannot publish event: every term must have at least one ticket type");
            }
            for (EventTermTicketTypeEntity ticketType : ticketTypes) {
                accessValidator.validateTicketPrice(ticketType.getPrice());
            }
        }
    }

    private void validateAllTermsEnded(UUID eventId) {
        List<EventTermEntity> terms = eventTermRepository.findAllByEventId(eventId);
        if (terms.isEmpty()) {
            throw new InvalidEventStateException("Cannot archive event without terms");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        boolean hasUnfinishedTerm = terms.stream()
                .anyMatch(term -> term.getEnd() == null || term.getEnd().isAfter(now));
        if (hasUnfinishedTerm) {
            throw new InvalidEventStateException("Cannot archive event while any term has not ended yet");
        }
    }

    private List<ValidatedTicketType> validateTicketTypeRequests(List<CreateTicketTypeRequest> requests) {
        List<ValidatedTicketType> validated = new ArrayList<>(requests.size());
        for (CreateTicketTypeRequest request : requests) {
            if (request == null) {
                throw new InvalidEventDataException("Ticket type entry must not be null");
            }
            String normalizedName = validateRequiredText(request.name(), MAX_TICKET_TYPE_NAME_LENGTH, "Ticket type name");
            accessValidator.validateTicketPrice(request.price());
            validated.add(new ValidatedTicketType(normalizedName, request.price()));
        }
        return validated;
    }

    private void validateSeatLimit(int seatLimit) {
        if (seatLimit < 1) {
            throw new InvalidEventDataException("Seat limit must be at least 1");
        }
    }

    private String validateEventName(String name) {
        return validateRequiredText(name, MAX_EVENT_NAME_LENGTH, "Event name");
    }

    private String validateEventDescription(String description) {
        return validateOptionalText(description, MAX_EVENT_DESCRIPTION_LENGTH, "Event description");
    }

    private String validateRequiredText(String value, int maxLength, String fieldLabel) {
        if (value == null || value.isBlank()) {
            throw new InvalidEventDataException(fieldLabel + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new InvalidEventDataException(fieldLabel + " must not exceed " + maxLength + " characters");
        }
        return trimmed;
    }

    private String validateOptionalText(String value, int maxLength, String fieldLabel) {
        if (value != null && value.length() > maxLength) {
            throw new InvalidEventDataException(fieldLabel + " must not exceed " + maxLength + " characters");
        }
        return value;
    }

    private UserRoleInEventEntity assignRole(EventEntity event, UserEntity user, RoleInEvent role) {
        UserRoleInEventEntity roleEntity = UserRoleInEventEntity.builder()
                .event(event)
                .user(user)
                .role(role)
                .build();
        UserRoleInEventEntity savedRole = userRoleInEventRepository.save(roleEntity);
        addRoleToEvent(event, savedRole);
        return savedRole;
    }

    private void addRoleToEvent(EventEntity event, UserRoleInEventEntity role) {
        if (event.getUserRoles() == null) {
            event.setUserRoles(new ArrayList<>());
        }
        event.getUserRoles().add(role);
    }

    private void addTermToEvent(EventEntity event, EventTermEntity term) {
        if (event.getTerms() == null) {
            event.setTerms(new ArrayList<>());
        }
        event.getTerms().add(term);
    }

    private void addTicketTypeToTerm(EventTermEntity term, EventTermTicketTypeEntity ticketType) {
        if (term.getTicketTypes() == null) {
            term.setTicketTypes(new ArrayList<>());
        }
        term.getTicketTypes().add(ticketType);
    }

    private record ValidatedTicketType(String name, float price) {
    }
}
