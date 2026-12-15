package pl.lodz.p.io.backend.event.management;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.lodz.p.io.backend.common.ForbiddenException;
import pl.lodz.p.io.backend.common.NotFoundException;
import pl.lodz.p.io.backend.common.UnauthorizedException;
import pl.lodz.p.io.backend.event.attendance.entity.EventTermAttendanceCheckSessionEntity;
import pl.lodz.p.io.backend.event.management.dto.request.ChangeEventStateRequest;
import pl.lodz.p.io.backend.event.management.dto.request.CreateEventRequest;
import pl.lodz.p.io.backend.event.management.dto.request.UpdateEventRequest;
import pl.lodz.p.io.backend.event.management.entity.EventEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermTicketTypeEntity;
import pl.lodz.p.io.backend.event.management.entity.UserRoleInEventEntity;
import pl.lodz.p.io.backend.event.management.exception.EventNotFoundException;
import pl.lodz.p.io.backend.event.management.exception.HelperConflictException;
import pl.lodz.p.io.backend.event.management.exception.InvalidEventDataException;
import pl.lodz.p.io.backend.event.management.exception.InvalidEventStateException;
import pl.lodz.p.io.backend.event.management.model.EventStatus;
import pl.lodz.p.io.backend.event.management.model.RoleInEvent;
import pl.lodz.p.io.backend.event.management.repository.*;
import pl.lodz.p.io.backend.event.management.service.EventTagService;
import pl.lodz.p.io.backend.event.management.service.impl.EventAccessValidator;
import pl.lodz.p.io.backend.event.management.service.impl.EventManagerImpl;
import pl.lodz.p.io.backend.event.registration.entity.RegistrationEntity;
import pl.lodz.p.io.backend.event.schedule.entity.ScheduleEntryEntity;
import pl.lodz.p.io.backend.event.ticket.service.EventTicketService;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.identity_provider.model.UserRole;
import pl.lodz.p.io.backend.identity_provider.service.CurrentUserProvider;
import pl.lodz.p.io.backend.identity_provider.service.UserService;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventManagerEventsAndHelpersTest {

    private static final Instant NOW_INSTANT = Instant.parse("2026-06-15T12:00:00Z");
    private static final LocalDateTime NOW = LocalDateTime.ofInstant(NOW_INSTANT, ZoneOffset.UTC);
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW_INSTANT, ZoneOffset.UTC);

    @Mock
    private EventEntityRepository eventRepository;

    @Mock
    private EventTermEntityRepository eventTermRepository;

    @Mock
    private EventTermTicketTypeEntityRepository ticketTypeRepository;

    @Mock
    private UserRoleInEventEntityRepository userRoleInEventRepository;

    @Mock
    private EventTagEntityRepository eventTagRepository;

    @Mock
    private EventTagService eventTagService;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @Mock
    private UserService userService;

    @Mock
    private EventTicketService eventTicketService;

    private EventManagerImpl eventManager;

    private UserEntity organizerUser;
    private UserEntity otherUser;
    private UserEntity adminUser;
    private UUID eventId;

    @BeforeEach
    void setUp() {
        EventAccessValidator accessValidator = new EventAccessValidator(currentUserProvider, userRoleInEventRepository);
        eventManager = new EventManagerImpl(
                eventRepository,
                eventTermRepository,
                ticketTypeRepository,
                userRoleInEventRepository,
                eventTagRepository,
                eventTagService,
                accessValidator,
                userService,
                eventTicketService,
                FIXED_CLOCK
        );

        organizerUser = user("Jan", "Kowalski", "jan@example.com", UserRole.UNIT);
        otherUser = user("Anna", "Nowak", "anna@example.com", UserRole.UNIT);
        adminUser = user("Admin", "System", "admin@example.com", UserRole.ADMIN);
        eventId = UUID.randomUUID();
    }

    @Test
    void createEventThrowsUnauthorizedForGuest() {
        when(currentUserProvider.isAuthenticated()).thenReturn(false);

        assertThatThrownBy(() -> eventManager.createEvent(new CreateEventRequest("Event", null, null, null)))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void createEventSavesDraftEventWithoutTermsAndAssignsOrganizerAndHelperRoles() {
        stubAuthenticatedUser(organizerUser);
        when(eventRepository.save(any(EventEntity.class))).thenAnswer(inv -> {
            EventEntity e = inv.getArgument(0);
            return EventEntity.builder()
                    .id(eventId)
                    .name(e.getName())
                    .description(e.getDescription())
                    .status(e.getStatus())
                    .build();
        });
        when(userRoleInEventRepository.save(any(UserRoleInEventEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        EventEntity created = eventManager.createEvent(new CreateEventRequest("  Konferencja  ", "Opis", null, null));

        assertThat(created.getId()).isEqualTo(eventId);
        assertThat(created.getName()).isEqualTo("Konferencja");
        assertThat(created.getDescription()).isEqualTo("Opis");
        assertThat(created.getStatus()).isEqualTo(EventStatus.DRAFT);
        assertThat(created.getTerms()).isEmpty();
        assertThat(created.getUserRoles())
                .hasSize(2)
                .extracting(UserRoleInEventEntity::getUser, UserRoleInEventEntity::getRole)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple(organizerUser, RoleInEvent.ORGANIZER),
                        org.assertj.core.groups.Tuple.tuple(organizerUser, RoleInEvent.EMPLOYEE)
                );
        verifyNoInteractions(eventTagService);
    }

    @Test
    void createEventDelegatesTagAssignmentWhenTagsProvided() {
        stubAuthenticatedUser(organizerUser);
        UUID tagId = UUID.randomUUID();
        when(eventRepository.save(any(EventEntity.class))).thenAnswer(inv -> {
            EventEntity e = inv.getArgument(0);
            return EventEntity.builder().id(eventId).name(e.getName()).status(e.getStatus()).build();
        });
        when(userRoleInEventRepository.save(any(UserRoleInEventEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        eventManager.createEvent(new CreateEventRequest("Warsztaty", null, Set.of(tagId), Set.of("AI")));

        verify(eventTagService).assignTagsToEvent(eventId, Set.of(tagId), Set.of("AI"));
    }

    @Test
    void createEventThrowsInvalidEventDataWhenNameIsBlank() {
        stubAuthenticatedUser(organizerUser);

        assertThatThrownBy(() -> eventManager.createEvent(new CreateEventRequest("   ", "Opis", null, null)))
                .isInstanceOf(InvalidEventDataException.class);
        verifyNoInteractions(eventRepository);
    }

    @Test
    void updateEventChangesOnlyNameWhenDescriptionIsNull() {
        EventEntity event = event(EventStatus.DRAFT);
        event.setDescription("Pierwotny opis");
        stubOrganizerOf(event);
        when(eventRepository.save(event)).thenReturn(event);

        EventEntity updated = eventManager.updateEvent(eventId, new UpdateEventRequest("  Nowa nazwa  ", null));

        assertThat(updated.getName()).isEqualTo("Nowa nazwa");
        assertThat(updated.getDescription()).isEqualTo("Pierwotny opis");
    }

    @Test
    void updateEventChangesOnlyDescriptionWhenNameIsNull() {
        EventEntity event = event(EventStatus.PUBLISHED);
        event.setName("Pierwotna nazwa");
        stubOrganizerOf(event);
        when(eventRepository.save(event)).thenReturn(event);

        EventEntity updated = eventManager.updateEvent(eventId, new UpdateEventRequest(null, "Nowy opis"));

        assertThat(updated.getName()).isEqualTo("Pierwotna nazwa");
        assertThat(updated.getDescription()).isEqualTo("Nowy opis");
    }

    @Test
    void updateEventThrowsNotFoundWhenEventMissing() {
        stubAuthenticatedUser(organizerUser);
        when(eventRepository.findById(eventId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventManager.updateEvent(eventId, new UpdateEventRequest("Nazwa", null)))
                .isInstanceOf(EventNotFoundException.class);
    }

    @Test
    void updateEventThrowsForbiddenForNonOrganizer() {
        EventEntity event = event(EventStatus.DRAFT);
        stubAuthenticatedUser(otherUser);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, otherUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(false);

        assertThatThrownBy(() -> eventManager.updateEvent(eventId, new UpdateEventRequest("Nazwa", null)))
                .isInstanceOf(ForbiddenException.class);
    }

    @ParameterizedTest
    @EnumSource(value = EventStatus.class, names = {"CANCELLED", "ARCHIVED"})
    void updateEventThrowsInvalidEventStateForNonEditableStatus(EventStatus status) {
        EventEntity event = event(status);
        stubOrganizerOf(event);

        assertThatThrownBy(() -> eventManager.updateEvent(eventId, new UpdateEventRequest("Nazwa", null)))
                .isInstanceOf(InvalidEventStateException.class);
    }

    @Test
    void deleteEventRemovesTagLinksFlushesAndDeletesEvent() {
        EventEntity event = event(EventStatus.DRAFT);
        stubOrganizerOf(event);
        when(eventTermRepository.findAllByEventId(eventId)).thenReturn(List.of());

        eventManager.deleteEvent(eventId);

        InOrder order = inOrder(eventTagRepository, eventRepository);
        order.verify(eventTagRepository).deleteAllByEventId(eventId);
        order.verify(eventTagRepository).flush();
        order.verify(eventRepository).delete(event);
    }

    @Test
    void deleteEventThrowsForbiddenForNonOrganizer() {
        EventEntity event = event(EventStatus.DRAFT);
        stubAuthenticatedUser(otherUser);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, otherUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(false);

        assertThatThrownBy(() -> eventManager.deleteEvent(eventId))
                .isInstanceOf(ForbiddenException.class);
        verify(eventRepository, never()).delete(any(EventEntity.class));
    }

    @Test
    void deleteEventThrowsConflictWhenTermHasRegistrations() {
        EventEntity event = event(EventStatus.PUBLISHED);
        stubOrganizerOf(event);
        EventTermEntity term = term(event, NOW.plusDays(1), NOW.plusDays(1).plusHours(2));
        term.setRegistrations(List.of(RegistrationEntity.builder().id(UUID.randomUUID()).eventTerm(term).build()));
        when(eventTermRepository.findAllByEventId(eventId)).thenReturn(List.of(term));

        assertThatThrownBy(() -> eventManager.deleteEvent(eventId))
                .isInstanceOf(InvalidEventStateException.class);
        verify(eventRepository, never()).delete(any(EventEntity.class));
    }

    @Test
    void deleteEventThrowsConflictWhenTermHasAttendanceSessions() {
        EventEntity event = event(EventStatus.PUBLISHED);
        stubOrganizerOf(event);
        EventTermEntity term = term(event, NOW.plusDays(1), NOW.plusDays(1).plusHours(2));
        term.setAttendanceCheckSessions(List.of(new EventTermAttendanceCheckSessionEntity()));
        when(eventTermRepository.findAllByEventId(eventId)).thenReturn(List.of(term));

        assertThatThrownBy(() -> eventManager.deleteEvent(eventId))
                .isInstanceOf(InvalidEventStateException.class);
        verify(eventRepository, never()).delete(any(EventEntity.class));
    }

    @Test
    void deleteEventThrowsConflictWhenTermHasScheduleEntries() {
        EventEntity event = event(EventStatus.PUBLISHED);
        stubOrganizerOf(event);
        EventTermEntity term = term(event, NOW.plusDays(1), NOW.plusDays(1).plusHours(2));
        term.setEventTermScheduleEntries(List.of(ScheduleEntryEntity.builder().id(UUID.randomUUID()).eventTerm(term).build()));
        when(eventTermRepository.findAllByEventId(eventId)).thenReturn(List.of(term));

        assertThatThrownBy(() -> eventManager.deleteEvent(eventId))
                .isInstanceOf(InvalidEventStateException.class);
        verify(eventRepository, never()).delete(any(EventEntity.class));
    }

    @Test
    void getEventDetailsReturnsPublishedEventForGuest() {
        EventEntity published = event(EventStatus.PUBLISHED);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(published));

        EventEntity result = eventManager.getEventDetails(eventId);

        assertThat(result).isSameAs(published);
    }

    @Test
    void getEventDetailsThrowsNotFoundWhenEventMissing() {
        when(eventRepository.findById(eventId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventManager.getEventDetails(eventId))
                .isInstanceOf(EventNotFoundException.class);
    }

    @Test
    void getEventDetailsThrowsUnauthorizedWhenGuestRequestsDraft() {
        EventEntity draft = event(EventStatus.DRAFT);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(draft));
        when(currentUserProvider.isAuthenticated()).thenReturn(false);

        assertThatThrownBy(() -> eventManager.getEventDetails(eventId))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void getOrganizerEventsExcludesArchivedWhenFlagFalse() {
        stubAuthenticatedUser(organizerUser);
        EventEntity draft = event(EventStatus.DRAFT);
        EventEntity archived = EventEntity.builder().id(UUID.randomUUID()).name("Old").status(EventStatus.ARCHIVED).build();
        when(eventRepository.findAllByUserIdAndRole(organizerUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(List.of(draft, archived));

        List<EventEntity> result = eventManager.getOrganizerEvents(false);

        assertThat(result).containsExactly(draft);
    }

    @Test
    void getOrganizerEventsIncludesArchivedWhenFlagTrue() {
        stubAuthenticatedUser(organizerUser);
        EventEntity draft = event(EventStatus.DRAFT);
        EventEntity archived = EventEntity.builder().id(UUID.randomUUID()).name("Old").status(EventStatus.ARCHIVED).build();
        when(eventRepository.findAllByUserIdAndRole(organizerUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(List.of(draft, archived));

        List<EventEntity> result = eventManager.getOrganizerEvents(true);

        assertThat(result).containsExactly(draft, archived);
    }

    @Test
    void changeEventStatePublishesDraftWhenTermsAndPricingValid() {
        EventEntity draft = event(EventStatus.DRAFT);
        stubOrganizerOf(draft);
        EventTermEntity term = term(draft, NOW.plusDays(1), NOW.plusDays(1).plusHours(2));
        EventTermTicketTypeEntity ticket = EventTermTicketTypeEntity.builder()
                .id(UUID.randomUUID()).eventTerm(term).name("Normal").price(50f).available(true).build();
        when(eventTermRepository.findAllByEventId(eventId)).thenReturn(List.of(term));
        when(ticketTypeRepository.findAllByEventTermId(term.getId())).thenReturn(List.of(ticket));
        when(eventRepository.save(draft)).thenReturn(draft);

        EventEntity updated = eventManager.changeEventState(eventId, new ChangeEventStateRequest(EventStatus.PUBLISHED));

        assertThat(updated.getStatus()).isEqualTo(EventStatus.PUBLISHED);
    }

    @Test
    void changeEventStateRejectsPublishingDraftWithoutTerms() {
        EventEntity draft = event(EventStatus.DRAFT);
        stubOrganizerOf(draft);
        when(eventTermRepository.findAllByEventId(eventId)).thenReturn(List.of());

        assertThatThrownBy(() -> eventManager.changeEventState(eventId, new ChangeEventStateRequest(EventStatus.PUBLISHED)))
                .isInstanceOf(InvalidEventStateException.class);
        assertThat(draft.getStatus()).isEqualTo(EventStatus.DRAFT);
    }

    @Test
    void changeEventStateRejectsPublishingDraftWhenTermHasNoTicketTypes() {
        EventEntity draft = event(EventStatus.DRAFT);
        stubOrganizerOf(draft);
        EventTermEntity term = term(draft, NOW.plusDays(1), NOW.plusDays(1).plusHours(2));
        when(eventTermRepository.findAllByEventId(eventId)).thenReturn(List.of(term));
        when(ticketTypeRepository.findAllByEventTermId(term.getId())).thenReturn(List.of());

        assertThatThrownBy(() -> eventManager.changeEventState(eventId, new ChangeEventStateRequest(EventStatus.PUBLISHED)))
                .isInstanceOf(InvalidEventStateException.class);
    }

    @Test
    void changeEventStateCancelsDraftForOrganizer() {
        EventEntity draft = event(EventStatus.DRAFT);
        stubOrganizerOf(draft);
        when(eventRepository.save(draft)).thenReturn(draft);

        EventEntity updated = eventManager.changeEventState(eventId, new ChangeEventStateRequest(EventStatus.CANCELLED));

        assertThat(updated.getStatus()).isEqualTo(EventStatus.CANCELLED);
    }

    @Test
    void changeEventStateCancelsPublishedForOrganizer() {
        EventEntity published = event(EventStatus.PUBLISHED);
        stubOrganizerOf(published);
        when(eventRepository.save(published)).thenReturn(published);

        EventEntity updated = eventManager.changeEventState(eventId, new ChangeEventStateRequest(EventStatus.CANCELLED));

        assertThat(updated.getStatus()).isEqualTo(EventStatus.CANCELLED);
    }

    @Test
    void changeEventStateUnpublishesPublishedToDraftForAdmin() {
        EventEntity published = event(EventStatus.PUBLISHED);
        stubAuthenticatedUser(adminUser);
        when(currentUserProvider.isAdmin()).thenReturn(true);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(published));
        when(eventRepository.save(published)).thenReturn(published);

        EventEntity updated = eventManager.changeEventState(eventId, new ChangeEventStateRequest(EventStatus.DRAFT));

        assertThat(updated.getStatus()).isEqualTo(EventStatus.DRAFT);
    }

    @Test
    void changeEventStateRejectsUnpublishingPublishedToDraftForOrganizer() {
        EventEntity published = event(EventStatus.PUBLISHED);
        stubAuthenticatedUser(organizerUser);
        when(currentUserProvider.isAdmin()).thenReturn(false);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(published));

        assertThatThrownBy(() -> eventManager.changeEventState(eventId, new ChangeEventStateRequest(EventStatus.DRAFT)))
                .isInstanceOf(ForbiddenException.class);
        assertThat(published.getStatus()).isEqualTo(EventStatus.PUBLISHED);
    }

    @Test
    void changeEventStateArchivesPublishedWhenAllTermsEnded() {
        EventEntity published = event(EventStatus.PUBLISHED);
        stubOrganizerOf(published);
        EventTermEntity endedTerm = term(published, NOW.minusDays(2), NOW.minusMinutes(1));
        when(eventTermRepository.findAllByEventId(eventId)).thenReturn(List.of(endedTerm));
        when(eventRepository.save(published)).thenReturn(published);

        EventEntity updated = eventManager.changeEventState(eventId, new ChangeEventStateRequest(EventStatus.ARCHIVED));

        assertThat(updated.getStatus()).isEqualTo(EventStatus.ARCHIVED);
    }

    @Test
    void changeEventStateArchivesPublishedWhenTermEndsExactlyNow() {
        EventEntity published = event(EventStatus.PUBLISHED);
        stubOrganizerOf(published);
        EventTermEntity endingNowTerm = term(published, NOW.minusHours(2), NOW);
        when(eventTermRepository.findAllByEventId(eventId)).thenReturn(List.of(endingNowTerm));
        when(eventRepository.save(published)).thenReturn(published);

        EventEntity updated = eventManager.changeEventState(eventId, new ChangeEventStateRequest(EventStatus.ARCHIVED));

        assertThat(updated.getStatus()).isEqualTo(EventStatus.ARCHIVED);
    }

    @Test
    void changeEventStateRejectsArchivingPublishedWhenAnyTermNotEnded() {
        EventEntity published = event(EventStatus.PUBLISHED);
        stubOrganizerOf(published);
        EventTermEntity endedTerm = term(published, NOW.minusDays(2), NOW.minusDays(1));
        EventTermEntity activeTerm = term(published, NOW.minusHours(1), NOW.plusHours(1));
        when(eventTermRepository.findAllByEventId(eventId)).thenReturn(List.of(endedTerm, activeTerm));

        assertThatThrownBy(() -> eventManager.changeEventState(eventId, new ChangeEventStateRequest(EventStatus.ARCHIVED)))
                .isInstanceOf(InvalidEventStateException.class);
    }

    @Test
    void changeEventStateRestoresArchivedToPublishedForOrganizer() {
        EventEntity archived = event(EventStatus.ARCHIVED);
        stubOrganizerOf(archived);
        when(eventRepository.save(archived)).thenReturn(archived);

        EventEntity updated = eventManager.changeEventState(eventId, new ChangeEventStateRequest(EventStatus.PUBLISHED));

        assertThat(updated.getStatus()).isEqualTo(EventStatus.PUBLISHED);
    }

    @ParameterizedTest
    @CsvSource({
            "DRAFT, DRAFT",
            "DRAFT, ARCHIVED",
            "ARCHIVED, DRAFT",
            "ARCHIVED, CANCELLED",
            "CANCELLED, DRAFT",
            "CANCELLED, PUBLISHED",
            "CANCELLED, ARCHIVED"
    })
    void changeEventStateRejectsInvalidTransitionForOrganizer(EventStatus from, EventStatus to) {
        EventEntity event = event(from);
        stubOrganizerOf(event);
        when(currentUserProvider.isAdmin()).thenReturn(false);

        assertThatThrownBy(() -> eventManager.changeEventState(eventId, new ChangeEventStateRequest(to)))
                .isInstanceOf(InvalidEventStateException.class);
    }

    @Test
    void changeEventStateThrowsForbiddenForUnrelatedUserOnInvalidTransition() {
        EventEntity cancelled = event(EventStatus.CANCELLED);
        stubAuthenticatedUser(otherUser);
        when(currentUserProvider.isAdmin()).thenReturn(false);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(cancelled));
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, otherUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(false);

        assertThatThrownBy(() -> eventManager.changeEventState(eventId, new ChangeEventStateRequest(EventStatus.PUBLISHED)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void addHelperAssignsEmployeeRoleToExistingUser() {
        EventEntity event = event(EventStatus.DRAFT);
        stubOrganizerOf(event);
        when(userService.getById(otherUser.getId())).thenReturn(otherUser);
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, otherUser.getId(), RoleInEvent.EMPLOYEE))
                .thenReturn(false);
        when(userRoleInEventRepository.save(any(UserRoleInEventEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        UserRoleInEventEntity result = eventManager.addHelper(eventId, otherUser.getId());

        assertThat(result.getUser()).isSameAs(otherUser);
        assertThat(result.getEvent()).isSameAs(event);
        assertThat(result.getRole()).isEqualTo(RoleInEvent.EMPLOYEE);
        assertThat(event.getUserRoles()).contains(result);
    }

    @Test
    void addHelperThrowsNotFoundWhenTargetUserMissing() {
        EventEntity event = event(EventStatus.DRAFT);
        stubOrganizerOf(event);
        UUID unknownUserId = UUID.randomUUID();
        when(userService.getById(unknownUserId)).thenThrow(new NotFoundException("User not found"));

        assertThatThrownBy(() -> eventManager.addHelper(eventId, unknownUserId))
                .isInstanceOf(NotFoundException.class);
        verify(userRoleInEventRepository, never()).save(any(UserRoleInEventEntity.class));
    }

    @Test
    void addHelperAllowsOrganizerToBeAddedAsHelper() {
        EventEntity event = event(EventStatus.DRAFT);
        stubOrganizerOf(event);
        when(userService.getById(organizerUser.getId())).thenReturn(organizerUser);
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, organizerUser.getId(), RoleInEvent.EMPLOYEE))
                .thenReturn(false);
        when(userRoleInEventRepository.save(any(UserRoleInEventEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        UserRoleInEventEntity result = eventManager.addHelper(eventId, organizerUser.getId());

        assertThat(result.getUser()).isSameAs(organizerUser);
        assertThat(result.getEvent()).isSameAs(event);
        assertThat(result.getRole()).isEqualTo(RoleInEvent.EMPLOYEE);
        assertThat(event.getUserRoles()).contains(result);
    }

    @Test
    void addHelperThrowsConflictWhenTargetUserIsAlreadyHelper() {
        EventEntity event = event(EventStatus.DRAFT);
        stubOrganizerOf(event);
        when(userService.getById(otherUser.getId())).thenReturn(otherUser);
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, otherUser.getId(), RoleInEvent.EMPLOYEE))
                .thenReturn(true);

        assertThatThrownBy(() -> eventManager.addHelper(eventId, otherUser.getId()))
                .isInstanceOf(HelperConflictException.class);
    }

    @Test
    void removeHelperDeletesRoleAndRemovesFromEventCollection() {
        EventEntity event = event(EventStatus.DRAFT);
        UserRoleInEventEntity helperRole = UserRoleInEventEntity.builder()
                .id(UUID.randomUUID())
                .event(event)
                .user(otherUser)
                .role(RoleInEvent.EMPLOYEE)
                .build();
        event.getUserRoles().add(helperRole);
        stubOrganizerOf(event);
        when(userRoleInEventRepository.findByEventIdAndUserIdAndRole(eventId, otherUser.getId(), RoleInEvent.EMPLOYEE))
                .thenReturn(Optional.of(helperRole));

        eventManager.removeHelper(eventId, otherUser.getId());

        assertThat(event.getUserRoles()).doesNotContain(helperRole);
        verify(userRoleInEventRepository).delete(helperRole);
    }

    @Test
    void removeHelperThrowsNotFoundWhenUserNotAssignedAsHelper() {
        EventEntity event = event(EventStatus.DRAFT);
        stubOrganizerOf(event);
        when(userRoleInEventRepository.findByEventIdAndUserIdAndRole(eventId, otherUser.getId(), RoleInEvent.EMPLOYEE))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventManager.removeHelper(eventId, otherUser.getId()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getHelpersReturnsEmployeesForOrganizer() {
        EventEntity event = event(EventStatus.PUBLISHED);
        stubOrganizerOf(event);
        when(currentUserProvider.isAdmin()).thenReturn(false);
        UserRoleInEventEntity helperRole = UserRoleInEventEntity.builder()
                .id(UUID.randomUUID())
                .event(event)
                .user(otherUser)
                .role(RoleInEvent.EMPLOYEE)
                .build();
        when(userRoleInEventRepository.findAllByEventIdAndRole(eventId, RoleInEvent.EMPLOYEE))
                .thenReturn(List.of(helperRole));

        List<UserRoleInEventEntity> helpers = eventManager.getHelpers(eventId);

        assertThat(helpers).containsExactly(helperRole);
    }

    @Test
    void getHelpersThrowsForbiddenForUnrelatedUser() {
        EventEntity event = event(EventStatus.PUBLISHED);
        stubAuthenticatedUser(otherUser);
        when(currentUserProvider.isAdmin()).thenReturn(false);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, otherUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(false);
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, otherUser.getId(), RoleInEvent.EMPLOYEE))
                .thenReturn(false);

        assertThatThrownBy(() -> eventManager.getHelpers(eventId))
                .isInstanceOf(ForbiddenException.class);
    }

    private void stubAuthenticatedUser(UserEntity user) {
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.of(user));
    }

    private void stubOrganizerOf(EventEntity event) {
        stubAuthenticatedUser(organizerUser);
        when(eventRepository.findById(event.getId())).thenReturn(Optional.of(event));
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(event.getId(), organizerUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(true);
    }

    private EventEntity event(EventStatus status) {
        return EventEntity.builder()
                .id(eventId)
                .name("Konferencja")
                .description("Opis")
                .status(status)
                .build();
    }

    private EventTermEntity term(EventEntity event, LocalDateTime start, LocalDateTime end) {
        return EventTermEntity.builder()
                .id(UUID.randomUUID())
                .event(event)
                .name("Termin 1")
                .location("Sala 1")
                .start(start)
                .end(end)
                .seatLimit(100)
                .build();
    }

    private UserEntity user(String firstName, String lastName, String email, UserRole role) {
        return UserEntity.builder()
                .id(UUID.randomUUID())
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .photoUrl("https://example.com/avatar.png")
                .passwordHash("hash")
                .role(role)
                .enabled(true)
                .build();
    }
}
