package pl.lodz.p.io.backend.event.management.mapper;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pl.lodz.p.io.backend.event.management.dto.response.*;
import pl.lodz.p.io.backend.event.management.entity.*;
import pl.lodz.p.io.backend.event.management.model.RoleInEvent;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;

@Component
@RequiredArgsConstructor
public class EventManagementMapper {

    private static final Comparator<TagEntity> TAG_COMPARATOR =
            Comparator.comparing(TagEntity::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                    .thenComparing(TagEntity::getId, Comparator.nullsLast(Comparator.naturalOrder()));

    private static final Comparator<EventTermEntity> TERM_COMPARATOR =
            Comparator.comparing(EventTermEntity::getStart, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(EventTermEntity::getEnd, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(EventTermEntity::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                    .thenComparing(EventTermEntity::getId, Comparator.nullsLast(Comparator.naturalOrder()));

    private static final Comparator<EventTermTicketTypeEntity> TICKET_TYPE_COMPARATOR =
            Comparator.comparing(EventTermTicketTypeEntity::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                    .thenComparing(EventTermTicketTypeEntity::getId, Comparator.nullsLast(Comparator.naturalOrder()));

    private static final Comparator<UserRoleInEventEntity> USER_ROLE_COMPARATOR =
            Comparator.comparing(
                            (UserRoleInEventEntity role) -> role.getUser() != null ? role.getUser().getLastName() : null,
                            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)
                    )
                    .thenComparing(
                            role -> role.getUser() != null ? role.getUser().getFirstName() : null,
                            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)
                    )
                    .thenComparing(
                            role -> role.getUser() != null ? role.getUser().getEmail() : null,
                            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)
                    )
                    .thenComparing(UserRoleInEventEntity::getId, Comparator.nullsLast(Comparator.naturalOrder()));

    private final Clock clock;

    public EventSummaryResponse toEventSummaryResponse(EventEntity event) {
        if (event == null) {
            return null;
        }
        List<EventTermEntity> terms = event.getTerms() != null ? event.getTerms() : List.of();
        return new EventSummaryResponse(
                event.getId(),
                event.getName(),
                event.getDescription(),
                event.getStatus(),
                extractOrganizerId(event),
                extractEventTags(event),
                terms.size(),
                findNearestTermStart(terms),
                event.getCreatedAt(),
                event.getUpdatedAt()
        );
    }

    public List<EventSummaryResponse> toEventSummaryResponses(Collection<EventEntity> events) {
        if (events == null || events.isEmpty()) {
            return List.of();
        }
        return events.stream()
                .filter(Objects::nonNull)
                .map(this::toEventSummaryResponse)
                .toList();
    }

    public EventDetailsResponse toEventDetailsResponse(EventEntity event) {
        if (event == null) {
            return null;
        }
        List<UserRoleInEventEntity> roles = event.getUserRoles() != null ? event.getUserRoles() : List.of();

        EventUserResponse organizer = roles.stream()
                .filter(Objects::nonNull)
                .filter(role -> role.getRole() == RoleInEvent.ORGANIZER)
                .findFirst()
                .map(this::toEventUserResponse)
                .orElse(null);

        List<EventUserResponse> helpers = roles.stream()
                .filter(Objects::nonNull)
                .filter(role -> role.getRole() == RoleInEvent.EMPLOYEE)
                .sorted(USER_ROLE_COMPARATOR)
                .map(this::toEventUserResponse)
                .toList();

        List<EventTermResponse> terms = (event.getTerms() != null ? event.getTerms() : List.<EventTermEntity>of()).stream()
                .filter(Objects::nonNull)
                .sorted(TERM_COMPARATOR)
                .map(this::toEventTermResponse)
                .toList();

        return new EventDetailsResponse(
                event.getId(),
                event.getName(),
                event.getDescription(),
                event.getStatus(),
                organizer,
                helpers,
                extractEventTags(event),
                terms,
                event.getCreatedAt(),
                event.getUpdatedAt()
        );
    }

    public EventTermResponse toEventTermResponse(EventTermEntity term) {
        if (term == null) {
            return null;
        }
        List<TicketTypeResponse> ticketTypes = (term.getTicketTypes() != null ? term.getTicketTypes() : List.<EventTermTicketTypeEntity>of())
                .stream()
                .filter(Objects::nonNull)
                .sorted(TICKET_TYPE_COMPARATOR)
                .map(this::toTicketTypeResponse)
                .toList();

        return new EventTermResponse(
                term.getId(),
                term.getEvent() != null ? term.getEvent().getId() : null,
                term.getName(),
                term.getDescription(),
                term.getLocation(),
                term.getStart(),
                term.getEnd(),
                term.getSeatLimit(),
                term.getRegistrationEnd(),
                ticketTypes,
                term.getCreatedAt(),
                term.getUpdatedAt()
        );
    }

    public TicketTypeResponse toTicketTypeResponse(EventTermTicketTypeEntity ticketType) {
        if (ticketType == null) {
            return null;
        }
        return new TicketTypeResponse(
                ticketType.getId(),
                ticketType.getEventTerm() != null ? ticketType.getEventTerm().getId() : null,
                ticketType.getName(),
                ticketType.getPrice(),
                ticketType.isAvailable()
        );
    }

    public TagResponse toTagResponse(TagEntity tag) {
        if (tag == null) {
            return null;
        }
        return new TagResponse(tag.getId(), tag.getName());
    }

    public List<TagResponse> toTagResponses(Collection<TagEntity> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }
        return tags.stream()
                .filter(Objects::nonNull)
                .map(this::toTagResponse)
                .toList();
    }

    public EventUserResponse toEventUserResponse(UserRoleInEventEntity userRole) {
        if (userRole == null) {
            return null;
        }
        UserEntity user = userRole.getUser();
        return new EventUserResponse(
                user != null ? user.getId() : null,
                user != null ? user.getFirstName() : null,
                user != null ? user.getLastName() : null,
                user != null ? user.getEmail() : null,
                userRole.getRole(),
                userRole.getCreatedAt()
        );
    }

    public List<EventUserResponse> toEventUserResponses(Collection<UserRoleInEventEntity> userRoles) {
        if (userRoles == null || userRoles.isEmpty()) {
            return List.of();
        }
        return userRoles.stream()
                .filter(Objects::nonNull)
                .sorted(USER_ROLE_COMPARATOR)
                .map(this::toEventUserResponse)
                .toList();
    }

    private UUID extractOrganizerId(EventEntity event) {
        if (event.getUserRoles() == null) {
            return null;
        }
        return event.getUserRoles().stream()
                .filter(Objects::nonNull)
                .filter(role -> role.getRole() == RoleInEvent.ORGANIZER && role.getUser() != null)
                .map(role -> role.getUser().getId())
                .findFirst()
                .orElse(null);
    }

    private List<TagResponse> extractEventTags(EventEntity event) {
        if (event.getEventTags() == null || event.getEventTags().isEmpty()) {
            return List.of();
        }
        Map<Object, TagEntity> uniqueTags = new LinkedHashMap<>();
        for (EventTagEntity eventTag : event.getEventTags()) {
            if (eventTag == null || eventTag.getTag() == null) {
                continue;
            }
            TagEntity tag = eventTag.getTag();
            Object key = tag.getId() != null ? tag.getId() : tag;
            uniqueTags.putIfAbsent(key, tag);
        }
        return uniqueTags.values().stream()
                .sorted(TAG_COMPARATOR)
                .map(this::toTagResponse)
                .toList();
    }

    private LocalDateTime findNearestTermStart(List<EventTermEntity> terms) {
        if (terms.isEmpty()) {
            return null;
        }
        LocalDateTime now = LocalDateTime.now(clock);

        Optional<LocalDateTime> nearestUpcoming = terms.stream()
                .filter(Objects::nonNull)
                .map(EventTermEntity::getStart)
                .filter(Objects::nonNull)
                .filter(start -> !start.isBefore(now))
                .min(Comparator.naturalOrder());

        return nearestUpcoming.orElseGet(() -> terms.stream()
                .filter(Objects::nonNull)
                .map(EventTermEntity::getStart)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null));

    }
}
