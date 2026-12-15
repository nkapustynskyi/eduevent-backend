package pl.lodz.p.io.backend.event.management;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.lodz.p.io.backend.common.ForbiddenException;
import pl.lodz.p.io.backend.common.UnauthorizedException;
import pl.lodz.p.io.backend.event.attendance.entity.EventTermAttendanceCheckSessionEntity;
import pl.lodz.p.io.backend.event.management.dto.request.CreateEventTermRequest;
import pl.lodz.p.io.backend.event.management.dto.request.CreateTicketTypeRequest;
import pl.lodz.p.io.backend.event.management.dto.request.UpdateEventTermRequest;
import pl.lodz.p.io.backend.event.management.dto.request.UpdateTicketTypeRequest;
import pl.lodz.p.io.backend.event.management.entity.EventEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermTicketTypeEntity;
import pl.lodz.p.io.backend.event.management.exception.EventTermNotFoundException;
import pl.lodz.p.io.backend.event.management.exception.InvalidEventDataException;
import pl.lodz.p.io.backend.event.management.exception.InvalidEventStateException;
import pl.lodz.p.io.backend.event.management.exception.MinimumTermRequiredException;
import pl.lodz.p.io.backend.event.management.exception.TermLimitExceededException;
import pl.lodz.p.io.backend.event.management.exception.TicketTypeInUseException;
import pl.lodz.p.io.backend.event.management.exception.TicketTypeNotFoundException;
import pl.lodz.p.io.backend.event.management.model.EventStatus;
import pl.lodz.p.io.backend.event.management.model.RoleInEvent;
import pl.lodz.p.io.backend.event.management.repository.EventEntityRepository;
import pl.lodz.p.io.backend.event.management.repository.EventTagEntityRepository;
import pl.lodz.p.io.backend.event.management.repository.EventTermEntityRepository;
import pl.lodz.p.io.backend.event.management.repository.EventTermTicketTypeEntityRepository;
import pl.lodz.p.io.backend.event.management.repository.UserRoleInEventEntityRepository;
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
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventManagerTermsAndPricingTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime START = LocalDateTime.of(2026, 7, 1, 10, 0);
    private static final LocalDateTime END = LocalDateTime.of(2026, 7, 1, 14, 0);
    private static final LocalDateTime REG_END = LocalDateTime.of(2026, 6, 30, 23, 59);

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
    private UUID eventId;
    private UUID termId;
    private UUID ticketTypeId;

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

        organizerUser = user("Jan", "Kowalski", "jan@example.com");
        otherUser = user("Anna", "Nowak", "anna@example.com");
        eventId = UUID.randomUUID();
        termId = UUID.randomUUID();
        ticketTypeId = UUID.randomUUID();
    }

    @Test
    void addEventTermSavesDraftTermWithoutTicketTypes() {
        EventEntity event = event(EventStatus.DRAFT);
        stubOrganizerOf(event);
        when(eventTermRepository.countByEventId(eventId)).thenReturn(0L);
        when(eventTermRepository.save(any(EventTermEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateEventTermRequest request = new CreateEventTermRequest(
                "  Dzień 1  ",
                "Opis terminu",
                "  Aula A1  ",
                START,
                END,
                100,
                REG_END,
                null
        );

        EventTermEntity saved = eventManager.addEventTerm(eventId, request);

        assertThat(saved.getEvent()).isSameAs(event);
        assertThat(saved.getName()).isEqualTo("Dzień 1");
        assertThat(saved.getDescription()).isEqualTo("Opis terminu");
        assertThat(saved.getLocation()).isEqualTo("Aula A1");
        assertThat(saved.getStart()).isEqualTo(START);
        assertThat(saved.getEnd()).isEqualTo(END);
        assertThat(saved.getSeatLimit()).isEqualTo(100);
        assertThat(saved.getRegistrationEnd()).isEqualTo(REG_END);
        assertThat(saved.getTicketTypes()).isEmpty();
        assertThat(event.getTerms()).contains(saved);
        verifyNoInteractions(ticketTypeRepository);
    }

    @Test
    void addEventTermSavesTermWithTicketTypesInPublishedEvent() {
        EventEntity event = event(EventStatus.PUBLISHED);
        stubOrganizerOf(event);
        when(eventTermRepository.countByEventId(eventId)).thenReturn(1L);
        when(eventTermRepository.save(any(EventTermEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(ticketTypeRepository.save(any(EventTermTicketTypeEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateEventTermRequest request = new CreateEventTermRequest(
                "Dzień 2",
                null,
                "Sala 12",
                START,
                END,
                50,
                null,
                List.of(
                        new CreateTicketTypeRequest("  Normalny  ", 99.5f),
                        new CreateTicketTypeRequest("Darmowy", 0f)
                )
        );

        EventTermEntity saved = eventManager.addEventTerm(eventId, request);

        assertThat(saved.getTicketTypes()).hasSize(2);
        assertThat(saved.getTicketTypes())
                .allSatisfy(tt -> {
                    assertThat(tt.getEventTerm()).isSameAs(saved);
                    assertThat(tt.isAvailable()).isTrue();
                });
        assertThat(saved.getTicketTypes())
                .extracting(EventTermTicketTypeEntity::getName)
                .containsExactly("Normalny", "Darmowy");
        assertThat(saved.getTicketTypes())
                .extracting(EventTermTicketTypeEntity::getPrice)
                .containsExactly(99.5f, 0f);
    }

    @Test
    void addEventTermThrowsInvalidDataWhenPublishedTermHasNoTicketTypes() {
        EventEntity event = event(EventStatus.PUBLISHED);
        stubOrganizerOf(event);
        when(eventTermRepository.countByEventId(eventId)).thenReturn(1L);

        CreateEventTermRequest request = new CreateEventTermRequest(
                "Dzień 2", null, "Sala 12", START, END, 50, null, List.of()
        );

        assertThatThrownBy(() -> eventManager.addEventTerm(eventId, request))
                .isInstanceOf(InvalidEventDataException.class);
        verify(eventTermRepository, never()).save(any(EventTermEntity.class));
    }

    @Test
    void addEventTermThrowsTermLimitExceededWhenEventAlreadyHas50Terms() {
        EventEntity event = event(EventStatus.DRAFT);
        stubOrganizerOf(event);
        when(eventTermRepository.countByEventId(eventId)).thenReturn(50L);

        CreateEventTermRequest request = new CreateEventTermRequest(
                "Termin 51", null, "Sala 1", START, END, 10, null, null
        );

        assertThatThrownBy(() -> eventManager.addEventTerm(eventId, request))
                .isInstanceOf(TermLimitExceededException.class);
        verify(eventTermRepository, never()).save(any(EventTermEntity.class));
    }

    @Test
    void addEventTermAllowsAddingFiftiethTermWhenEventHas49Terms() {
        EventEntity event = event(EventStatus.DRAFT);
        stubOrganizerOf(event);
        when(eventTermRepository.countByEventId(eventId)).thenReturn(49L);
        when(eventTermRepository.save(any(EventTermEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateEventTermRequest request = new CreateEventTermRequest(
                "Termin 50", null, "Sala 1", START, END, 10, null, null
        );

        EventTermEntity saved = eventManager.addEventTerm(eventId, request);

        assertThat(saved.getName()).isEqualTo("Termin 50");
        verify(eventTermRepository).save(any(EventTermEntity.class));
    }

    @Test
    void addEventTermThrowsInvalidStateForCancelledEvent() {
        EventEntity event = event(EventStatus.CANCELLED);
        stubOrganizerOf(event);

        CreateEventTermRequest request = new CreateEventTermRequest(
                "Dzień 1", null, "Sala 1", START, END, 10, null, null
        );

        assertThatThrownBy(() -> eventManager.addEventTerm(eventId, request))
                .isInstanceOf(InvalidEventStateException.class);
        verifyNoInteractions(eventTermRepository);
    }

    @Test
    void addEventTermThrowsInvalidStateForArchivedEvent() {
        EventEntity event = event(EventStatus.ARCHIVED);
        stubOrganizerOf(event);

        CreateEventTermRequest request = new CreateEventTermRequest(
                "Dzień 1", null, "Sala 1", START, END, 10, null, null
        );

        assertThatThrownBy(() -> eventManager.addEventTerm(eventId, request))
                .isInstanceOf(InvalidEventStateException.class);
        verifyNoInteractions(eventTermRepository);
    }

    @Test
    void addEventTermThrowsForbiddenForNonOrganizer() {
        EventEntity event = event(EventStatus.DRAFT);
        stubNonOrganizerOf(event);

        CreateEventTermRequest request = new CreateEventTermRequest(
                "Dzień 1", null, "Sala 1", START, END, 10, null, null
        );

        assertThatThrownBy(() -> eventManager.addEventTerm(eventId, request))
                .isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(eventTermRepository);
    }

    @Test
    void addEventTermThrowsInvalidDataWhenEndNotAfterStart() {
        EventEntity event = event(EventStatus.DRAFT);
        stubOrganizerOf(event);
        when(eventTermRepository.countByEventId(eventId)).thenReturn(0L);

        CreateEventTermRequest request = new CreateEventTermRequest(
                "Dzień 1", null, "Sala 1", START, START, 10, null, null
        );

        assertThatThrownBy(() -> eventManager.addEventTerm(eventId, request))
                .isInstanceOf(InvalidEventDataException.class);
        verify(eventTermRepository, never()).save(any(EventTermEntity.class));
    }

    @Test
    void addEventTermThrowsInvalidDataWhenRegistrationEndAfterTermEnd() {
        EventEntity event = event(EventStatus.DRAFT);
        stubOrganizerOf(event);
        when(eventTermRepository.countByEventId(eventId)).thenReturn(0L);

        CreateEventTermRequest request = new CreateEventTermRequest(
                "Dzień 1", null, "Sala 1", START, END, 10, END.plusMinutes(1), null
        );

        assertThatThrownBy(() -> eventManager.addEventTerm(eventId, request))
                .isInstanceOf(InvalidEventDataException.class);
        verify(eventTermRepository, never()).save(any(EventTermEntity.class));
    }

    @Test
    void addEventTermThrowsInvalidDataWhenSeatLimitBelowOne() {
        EventEntity event = event(EventStatus.DRAFT);
        stubOrganizerOf(event);
        when(eventTermRepository.countByEventId(eventId)).thenReturn(0L);

        CreateEventTermRequest request = new CreateEventTermRequest(
                "Dzień 1", null, "Sala 1", START, END, 0, null, null
        );

        assertThatThrownBy(() -> eventManager.addEventTerm(eventId, request))
                .isInstanceOf(InvalidEventDataException.class);
        verify(eventTermRepository, never()).save(any(EventTermEntity.class));
    }

    @Test
    void addEventTermDoesNotSaveTermWhenTicketTypePriceInvalid() {
        EventEntity event = event(EventStatus.DRAFT);
        stubOrganizerOf(event);
        when(eventTermRepository.countByEventId(eventId)).thenReturn(0L);

        CreateEventTermRequest request = new CreateEventTermRequest(
                "Dzień 1", null, "Sala 1", START, END, 10, null,
                List.of(new CreateTicketTypeRequest("VIP", -10f))
        );

        assertThatThrownBy(() -> eventManager.addEventTerm(eventId, request))
                .isInstanceOf(InvalidEventDataException.class);
        verify(eventTermRepository, never()).save(any(EventTermEntity.class));
        verifyNoInteractions(ticketTypeRepository);
    }

    @Test
    void updateEventTermUpdatesOnlyProvidedNameAndLocation() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        stubOrganizerForTerm(term);
        when(eventTermRepository.save(term)).thenReturn(term);

        UpdateEventTermRequest request = new UpdateEventTermRequest(
                "  Nowa nazwa  ", null, "  Nowa sala  ", null, null, null, null
        );

        EventTermEntity updated = eventManager.updateEventTerm(termId, request);

        assertThat(updated.getName()).isEqualTo("Nowa nazwa");
        assertThat(updated.getLocation()).isEqualTo("Nowa sala");
        assertThat(updated.getDescription()).isEqualTo("Opis");
        assertThat(updated.getStart()).isEqualTo(START);
        assertThat(updated.getEnd()).isEqualTo(END);
        assertThat(updated.getSeatLimit()).isEqualTo(50);
        assertThat(updated.getRegistrationEnd()).isEqualTo(REG_END);
    }

    @Test
    void updateEventTermValidatesEffectiveDateRangeWhenOnlyStartUpdated() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        stubOrganizerForTerm(term);

        UpdateEventTermRequest request = new UpdateEventTermRequest(
                "Nowa nazwa", null, null, END.plusHours(1), null, null, null
        );

        assertThatThrownBy(() -> eventManager.updateEventTerm(termId, request))
                .isInstanceOf(InvalidEventDataException.class);
        assertThat(term.getName()).isEqualTo("Termin 1");
        assertThat(term.getStart()).isEqualTo(START);
        verify(eventTermRepository, never()).save(any(EventTermEntity.class));
    }

    @Test
    void updateEventTermValidatesEffectiveRegistrationEndWhenOnlyEndShortened() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        term.setRegistrationEnd(START.plusHours(2));
        stubOrganizerForTerm(term);

        UpdateEventTermRequest request = new UpdateEventTermRequest(
                null, null, null, null, START.plusHours(1), null, null
        );

        assertThatThrownBy(() -> eventManager.updateEventTerm(termId, request))
                .isInstanceOf(InvalidEventDataException.class);
        assertThat(term.getEnd()).isEqualTo(END);
        verify(eventTermRepository, never()).save(any(EventTermEntity.class));
    }

    @Test
    void updateEventTermUpdatesStartAndSeatLimitWhenResultingRangeValid() {
        EventEntity event = event(EventStatus.PUBLISHED);
        EventTermEntity term = term(event);
        stubOrganizerForTerm(term);
        when(eventTermRepository.save(term)).thenReturn(term);

        LocalDateTime newStart = START.plusHours(1);
        UpdateEventTermRequest request = new UpdateEventTermRequest(
                null, null, null, newStart, null, 75, null
        );

        EventTermEntity updated = eventManager.updateEventTerm(termId, request);

        assertThat(updated.getStart()).isEqualTo(newStart);
        assertThat(updated.getEnd()).isEqualTo(END);
        assertThat(updated.getSeatLimit()).isEqualTo(75);
    }

    @Test
    void updateEventTermThrowsNotFoundWhenTermMissing() {
        stubAuthenticatedUser(organizerUser);
        when(eventTermRepository.findById(termId)).thenReturn(Optional.empty());

        UpdateEventTermRequest request = new UpdateEventTermRequest("Nowa", null, null, null, null, null, null);

        assertThatThrownBy(() -> eventManager.updateEventTerm(termId, request))
                .isInstanceOf(EventTermNotFoundException.class);
    }

    @Test
    void updateEventTermThrowsInvalidStateForArchivedEvent() {
        EventEntity event = event(EventStatus.ARCHIVED);
        EventTermEntity term = term(event);
        stubOrganizerForTerm(term);

        UpdateEventTermRequest request = new UpdateEventTermRequest("Nowa", null, null, null, null, null, null);

        assertThatThrownBy(() -> eventManager.updateEventTerm(termId, request))
                .isInstanceOf(InvalidEventStateException.class);
        verify(eventTermRepository, never()).save(any(EventTermEntity.class));
    }

    @Test
    void updateEventTermThrowsForbiddenForNonOrganizer() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        stubNonOrganizerForTerm(term);

        UpdateEventTermRequest request = new UpdateEventTermRequest("Nowa", null, null, null, null, null, null);

        assertThatThrownBy(() -> eventManager.updateEventTerm(termId, request))
                .isInstanceOf(ForbiddenException.class);
        verify(eventTermRepository, never()).save(any(EventTermEntity.class));
    }

    @Test
    void deleteEventTermAllowsDeletingLastTermInDraftEvent() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        event.getTerms().add(term);
        stubOrganizerForTerm(term);

        eventManager.deleteEventTerm(termId);

        assertThat(event.getTerms()).doesNotContain(term);
        verify(eventTermRepository).delete(term);
    }

    @Test
    void deleteEventTermDeletesTermInPublishedEventWhenMultipleTermsExist() {
        EventEntity event = event(EventStatus.PUBLISHED);
        EventTermEntity term = term(event);
        event.getTerms().add(term);
        stubOrganizerForTerm(term);
        when(eventTermRepository.countByEventId(eventId)).thenReturn(2L);

        eventManager.deleteEventTerm(termId);

        assertThat(event.getTerms()).doesNotContain(term);
        verify(eventTermRepository).delete(term);
    }

    @Test
    void deleteEventTermThrowsMinimumTermRequiredWhenLastTermInPublishedEvent() {
        EventEntity event = event(EventStatus.PUBLISHED);
        EventTermEntity term = term(event);
        stubOrganizerForTerm(term);
        when(eventTermRepository.countByEventId(eventId)).thenReturn(1L);

        assertThatThrownBy(() -> eventManager.deleteEventTerm(termId))
                .isInstanceOf(MinimumTermRequiredException.class);
        verify(eventTermRepository, never()).delete(any(EventTermEntity.class));
    }

    @Test
    void deleteEventTermThrowsInvalidStateWhenTermHasRegistrations() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        term.setRegistrations(List.of(RegistrationEntity.builder().id(UUID.randomUUID()).eventTerm(term).build()));
        stubOrganizerForTerm(term);

        assertThatThrownBy(() -> eventManager.deleteEventTerm(termId))
                .isInstanceOf(InvalidEventStateException.class);
        verify(eventTermRepository, never()).delete(any(EventTermEntity.class));
    }

    @Test
    void deleteEventTermThrowsInvalidStateWhenTermHasAttendanceSessions() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        term.setAttendanceCheckSessions(List.of(new EventTermAttendanceCheckSessionEntity()));
        stubOrganizerForTerm(term);

        assertThatThrownBy(() -> eventManager.deleteEventTerm(termId))
                .isInstanceOf(InvalidEventStateException.class);
        verify(eventTermRepository, never()).delete(any(EventTermEntity.class));
    }

    @Test
    void deleteEventTermThrowsInvalidStateWhenTermHasScheduleEntries() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        term.setEventTermScheduleEntries(List.of(ScheduleEntryEntity.builder().id(UUID.randomUUID()).eventTerm(term).build()));
        stubOrganizerForTerm(term);

        assertThatThrownBy(() -> eventManager.deleteEventTerm(termId))
                .isInstanceOf(InvalidEventStateException.class);
        verify(eventTermRepository, never()).delete(any(EventTermEntity.class));
    }

    @Test
    void deleteEventTermThrowsInvalidStateForCancelledEvent() {
        EventEntity event = event(EventStatus.CANCELLED);
        EventTermEntity term = term(event);
        stubOrganizerForTerm(term);

        assertThatThrownBy(() -> eventManager.deleteEventTerm(termId))
                .isInstanceOf(InvalidEventStateException.class);
        verify(eventTermRepository, never()).delete(any(EventTermEntity.class));
    }

    @Test
    void deleteEventTermThrowsForbiddenForNonOrganizer() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        stubNonOrganizerForTerm(term);

        assertThatThrownBy(() -> eventManager.deleteEventTerm(termId))
                .isInstanceOf(ForbiddenException.class);
        verify(eventTermRepository, never()).delete(any(EventTermEntity.class));
    }

    @Test
    void getEventTermDetailsReturnsTermOfPublishedEventForGuest() {
        EventEntity event = event(EventStatus.PUBLISHED);
        EventTermEntity term = term(event);
        when(eventTermRepository.findById(termId)).thenReturn(Optional.of(term));

        EventTermEntity result = eventManager.getEventTermDetails(termId);

        assertThat(result).isSameAs(term);
    }

    @Test
    void getEventTermDetailsThrowsUnauthorizedForDraftEventAsGuest() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        when(eventTermRepository.findById(termId)).thenReturn(Optional.of(term));
        when(currentUserProvider.isAuthenticated()).thenReturn(false);

        assertThatThrownBy(() -> eventManager.getEventTermDetails(termId))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void getEventTermDetailsReturnsTermOfDraftEventForHelper() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        when(eventTermRepository.findById(termId)).thenReturn(Optional.of(term));
        stubAuthenticatedUser(otherUser);
        when(currentUserProvider.isAdmin()).thenReturn(false);
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, otherUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(false);
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, otherUser.getId(), RoleInEvent.EMPLOYEE))
                .thenReturn(true);

        EventTermEntity result = eventManager.getEventTermDetails(termId);

        assertThat(result).isSameAs(term);
    }

    @Test
    void getEventTermDetailsThrowsNotFoundWhenTermMissing() {
        when(eventTermRepository.findById(termId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventManager.getEventTermDetails(termId))
                .isInstanceOf(EventTermNotFoundException.class);
    }

    @Test
    void addTicketTypeSavesAvailableTicketTypeAndLinksToTerm() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        stubOrganizerForTerm(term);
        when(ticketTypeRepository.save(any(EventTermTicketTypeEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        EventTermTicketTypeEntity saved = eventManager.addTicketType(termId, new CreateTicketTypeRequest("  VIP  ", 120.5f));

        assertThat(saved.getEventTerm()).isSameAs(term);
        assertThat(saved.getName()).isEqualTo("VIP");
        assertThat(saved.getPrice()).isEqualTo(120.5f);
        assertThat(saved.isAvailable()).isTrue();
        assertThat(term.getTicketTypes()).contains(saved);
    }

    @Test
    void addTicketTypeAllowsFreeTicketWithZeroPrice() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        stubOrganizerForTerm(term);
        when(ticketTypeRepository.save(any(EventTermTicketTypeEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        EventTermTicketTypeEntity saved = eventManager.addTicketType(termId, new CreateTicketTypeRequest("Darmowy", 0f));

        assertThat(saved.getPrice()).isEqualTo(0f);
    }

    @Test
    void addTicketTypeThrowsInvalidDataWhenPriceNegative() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        stubOrganizerForTerm(term);

        assertThatThrownBy(() -> eventManager.addTicketType(termId, new CreateTicketTypeRequest("VIP", -1f)))
                .isInstanceOf(InvalidEventDataException.class);
        verifyNoInteractions(ticketTypeRepository);
    }

    @Test
    void addTicketTypeThrowsInvalidDataWhenPriceNaN() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        stubOrganizerForTerm(term);

        assertThatThrownBy(() -> eventManager.addTicketType(termId, new CreateTicketTypeRequest("VIP", Float.NaN)))
                .isInstanceOf(InvalidEventDataException.class);
        verifyNoInteractions(ticketTypeRepository);
    }

    @Test
    void addTicketTypeThrowsInvalidStateForCancelledEvent() {
        EventEntity event = event(EventStatus.CANCELLED);
        EventTermEntity term = term(event);
        stubOrganizerForTerm(term);

        assertThatThrownBy(() -> eventManager.addTicketType(termId, new CreateTicketTypeRequest("VIP", 50f)))
                .isInstanceOf(InvalidEventStateException.class);
        verifyNoInteractions(ticketTypeRepository);
    }

    @Test
    void addTicketTypeThrowsForbiddenForNonOrganizer() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        stubNonOrganizerForTerm(term);

        assertThatThrownBy(() -> eventManager.addTicketType(termId, new CreateTicketTypeRequest("VIP", 50f)))
                .isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(ticketTypeRepository);
    }

    @Test
    void updateTicketTypeUpdatesOnlyPriceWhenNameIsNull() {
        EventEntity event = event(EventStatus.PUBLISHED);
        EventTermEntity term = term(event);
        EventTermTicketTypeEntity ticketType = ticketType(term);
        stubOrganizerForTicketType(ticketType);
        when(eventTicketService.hasIssuedTicketsForType(ticketTypeId)).thenReturn(false);
        when(ticketTypeRepository.save(ticketType)).thenReturn(ticketType);

        EventTermTicketTypeEntity updated = eventManager.updateTicketType(ticketTypeId, new UpdateTicketTypeRequest(null, 80f));

        assertThat(updated.getName()).isEqualTo("Normalny");
        assertThat(updated.getPrice()).isEqualTo(80f);
    }

    @Test
    void updateTicketTypeUpdatesOnlyNameWhenPriceIsNull() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        EventTermTicketTypeEntity ticketType = ticketType(term);
        stubOrganizerForTicketType(ticketType);
        when(eventTicketService.hasIssuedTicketsForType(ticketTypeId)).thenReturn(false);
        when(ticketTypeRepository.save(ticketType)).thenReturn(ticketType);

        EventTermTicketTypeEntity updated = eventManager.updateTicketType(ticketTypeId, new UpdateTicketTypeRequest("  Ulgowy  ", null));

        assertThat(updated.getName()).isEqualTo("Ulgowy");
        assertThat(updated.getPrice()).isEqualTo(50f);
    }

    @Test
    void updateTicketTypeThrowsTicketTypeInUseWhenTicketsAlreadyIssued() {
        EventEntity event = event(EventStatus.PUBLISHED);
        EventTermEntity term = term(event);
        EventTermTicketTypeEntity ticketType = ticketType(term);
        stubOrganizerForTicketType(ticketType);
        when(eventTicketService.hasIssuedTicketsForType(ticketTypeId)).thenReturn(true);

        assertThatThrownBy(() -> eventManager.updateTicketType(ticketTypeId, new UpdateTicketTypeRequest("Zmiana", 99f)))
                .isInstanceOf(TicketTypeInUseException.class);
        assertThat(ticketType.getName()).isEqualTo("Normalny");
        assertThat(ticketType.getPrice()).isEqualTo(50f);
        verify(ticketTypeRepository, never()).save(any(EventTermTicketTypeEntity.class));
    }

    @Test
    void updateTicketTypeThrowsInvalidDataWhenNewPriceNegative() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        EventTermTicketTypeEntity ticketType = ticketType(term);
        stubOrganizerForTicketType(ticketType);
        when(eventTicketService.hasIssuedTicketsForType(ticketTypeId)).thenReturn(false);

        assertThatThrownBy(() -> eventManager.updateTicketType(ticketTypeId, new UpdateTicketTypeRequest("Nowa", -5f)))
                .isInstanceOf(InvalidEventDataException.class);
        assertThat(ticketType.getName()).isEqualTo("Normalny");
        assertThat(ticketType.getPrice()).isEqualTo(50f);
        verify(ticketTypeRepository, never()).save(any(EventTermTicketTypeEntity.class));
    }

    @Test
    void updateTicketTypeThrowsNotFoundWhenMissing() {
        stubAuthenticatedUser(organizerUser);
        when(ticketTypeRepository.findById(ticketTypeId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventManager.updateTicketType(ticketTypeId, new UpdateTicketTypeRequest("Nowa", 10f)))
                .isInstanceOf(TicketTypeNotFoundException.class);
    }

    @Test
    void updateTicketTypeThrowsForbiddenForNonOrganizer() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        EventTermTicketTypeEntity ticketType = ticketType(term);
        stubNonOrganizerForTicketType(ticketType);

        assertThatThrownBy(() -> eventManager.updateTicketType(ticketTypeId, new UpdateTicketTypeRequest("Nowa", 10f)))
                .isInstanceOf(ForbiddenException.class);
        verify(ticketTypeRepository, never()).save(any(EventTermTicketTypeEntity.class));
    }

    @Test
    void disableTicketTypeMarksAvailableFalseWithoutCheckingIssuedTickets() {
        EventEntity event = event(EventStatus.PUBLISHED);
        EventTermEntity term = term(event);
        EventTermTicketTypeEntity ticketType = ticketType(term);
        stubOrganizerForTicketType(ticketType);
        when(ticketTypeRepository.save(ticketType)).thenReturn(ticketType);

        EventTermTicketTypeEntity disabled = eventManager.disableTicketType(ticketTypeId);

        assertThat(disabled.isAvailable()).isFalse();
        verifyNoInteractions(eventTicketService);
    }

    @Test
    void disableTicketTypeThrowsInvalidStateForArchivedEvent() {
        EventEntity event = event(EventStatus.ARCHIVED);
        EventTermEntity term = term(event);
        EventTermTicketTypeEntity ticketType = ticketType(term);
        stubOrganizerForTicketType(ticketType);

        assertThatThrownBy(() -> eventManager.disableTicketType(ticketTypeId))
                .isInstanceOf(InvalidEventStateException.class);
        assertThat(ticketType.isAvailable()).isTrue();
    }

    @Test
    void disableTicketTypeThrowsForbiddenForNonOrganizer() {
        EventEntity event = event(EventStatus.PUBLISHED);
        EventTermEntity term = term(event);
        EventTermTicketTypeEntity ticketType = ticketType(term);
        stubNonOrganizerForTicketType(ticketType);

        assertThatThrownBy(() -> eventManager.disableTicketType(ticketTypeId))
                .isInstanceOf(ForbiddenException.class);
        assertThat(ticketType.isAvailable()).isTrue();
    }

    @Test
    void deleteTicketTypeAllowsDeletingLastTicketTypeInDraftEvent() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        EventTermTicketTypeEntity ticketType = ticketType(term);
        term.getTicketTypes().add(ticketType);
        stubOrganizerForTicketType(ticketType);
        when(eventTicketService.hasIssuedTicketsForType(ticketTypeId)).thenReturn(false);

        eventManager.deleteTicketType(ticketTypeId);

        assertThat(term.getTicketTypes()).doesNotContain(ticketType);
        verify(ticketTypeRepository).delete(ticketType);
    }

    @Test
    void deleteTicketTypeDeletesInPublishedEventWhenMultipleTypesExist() {
        EventEntity event = event(EventStatus.PUBLISHED);
        EventTermEntity term = term(event);
        EventTermTicketTypeEntity ticketType = ticketType(term);
        term.getTicketTypes().add(ticketType);
        stubOrganizerForTicketType(ticketType);
        when(eventTicketService.hasIssuedTicketsForType(ticketTypeId)).thenReturn(false);
        when(ticketTypeRepository.countByEventTermId(termId)).thenReturn(2L);

        eventManager.deleteTicketType(ticketTypeId);

        assertThat(term.getTicketTypes()).doesNotContain(ticketType);
        verify(ticketTypeRepository).delete(ticketType);
    }

    @Test
    void deleteTicketTypeThrowsInvalidStateWhenLastTicketTypeInPublishedEvent() {
        EventEntity event = event(EventStatus.PUBLISHED);
        EventTermEntity term = term(event);
        EventTermTicketTypeEntity ticketType = ticketType(term);
        stubOrganizerForTicketType(ticketType);
        when(eventTicketService.hasIssuedTicketsForType(ticketTypeId)).thenReturn(false);
        when(ticketTypeRepository.countByEventTermId(termId)).thenReturn(1L);

        assertThatThrownBy(() -> eventManager.deleteTicketType(ticketTypeId))
                .isInstanceOf(InvalidEventStateException.class);
        verify(ticketTypeRepository, never()).delete(any(EventTermTicketTypeEntity.class));
    }

    @Test
    void deleteTicketTypeThrowsTicketTypeInUseWhenTicketsAlreadyIssued() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        EventTermTicketTypeEntity ticketType = ticketType(term);
        stubOrganizerForTicketType(ticketType);
        when(eventTicketService.hasIssuedTicketsForType(ticketTypeId)).thenReturn(true);

        assertThatThrownBy(() -> eventManager.deleteTicketType(ticketTypeId))
                .isInstanceOf(TicketTypeInUseException.class);
        verify(ticketTypeRepository, never()).delete(any(EventTermTicketTypeEntity.class));
    }

    @Test
    void deleteTicketTypeThrowsInvalidStateForCancelledEvent() {
        EventEntity event = event(EventStatus.CANCELLED);
        EventTermEntity term = term(event);
        EventTermTicketTypeEntity ticketType = ticketType(term);
        stubOrganizerForTicketType(ticketType);

        assertThatThrownBy(() -> eventManager.deleteTicketType(ticketTypeId))
                .isInstanceOf(InvalidEventStateException.class);
        verify(ticketTypeRepository, never()).delete(any(EventTermTicketTypeEntity.class));
    }

    @Test
    void deleteTicketTypeThrowsForbiddenForNonOrganizer() {
        EventEntity event = event(EventStatus.DRAFT);
        EventTermEntity term = term(event);
        EventTermTicketTypeEntity ticketType = ticketType(term);
        stubNonOrganizerForTicketType(ticketType);

        assertThatThrownBy(() -> eventManager.deleteTicketType(ticketTypeId))
                .isInstanceOf(ForbiddenException.class);
        verify(ticketTypeRepository, never()).delete(any(EventTermTicketTypeEntity.class));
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

    private void stubNonOrganizerOf(EventEntity event) {
        stubAuthenticatedUser(otherUser);
        when(eventRepository.findById(event.getId())).thenReturn(Optional.of(event));
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(event.getId(), otherUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(false);
    }

    private void stubOrganizerForTerm(EventTermEntity term) {
        stubAuthenticatedUser(organizerUser);
        when(eventTermRepository.findById(term.getId())).thenReturn(Optional.of(term));
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(term.getEvent().getId(), organizerUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(true);
    }

    private void stubNonOrganizerForTerm(EventTermEntity term) {
        stubAuthenticatedUser(otherUser);
        when(eventTermRepository.findById(term.getId())).thenReturn(Optional.of(term));
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(term.getEvent().getId(), otherUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(false);
    }

    private void stubOrganizerForTicketType(EventTermTicketTypeEntity ticketType) {
        stubAuthenticatedUser(organizerUser);
        when(ticketTypeRepository.findById(ticketType.getId())).thenReturn(Optional.of(ticketType));
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(
                ticketType.getEventTerm().getEvent().getId(), organizerUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(true);
    }

    private void stubNonOrganizerForTicketType(EventTermTicketTypeEntity ticketType) {
        stubAuthenticatedUser(otherUser);
        when(ticketTypeRepository.findById(ticketType.getId())).thenReturn(Optional.of(ticketType));
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(
                ticketType.getEventTerm().getEvent().getId(), otherUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(false);
    }

    private EventEntity event(EventStatus status) {
        return EventEntity.builder()
                .id(eventId)
                .name("Konferencja")
                .description("Opis wydarzenia")
                .status(status)
                .build();
    }

    private EventTermEntity term(EventEntity event) {
        return EventTermEntity.builder()
                .id(termId)
                .event(event)
                .name("Termin 1")
                .description("Opis")
                .location("Sala 1")
                .start(START)
                .end(END)
                .seatLimit(50)
                .registrationEnd(REG_END)
                .build();
    }

    private EventTermTicketTypeEntity ticketType(EventTermEntity term) {
        return EventTermTicketTypeEntity.builder()
                .id(ticketTypeId)
                .eventTerm(term)
                .name("Normalny")
                .price(50f)
                .available(true)
                .build();
    }

    private UserEntity user(String firstName, String lastName, String email) {
        return UserEntity.builder()
                .id(UUID.randomUUID())
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .photoUrl("https://example.com/avatar.png")
                .passwordHash("hash")
                .role(UserRole.UNIT)
                .enabled(true)
                .build();
    }
}
