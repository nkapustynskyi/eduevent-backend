package pl.lodz.p.io.backend.event.management;

import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.lodz.p.io.backend.event.management.dto.response.*;
import pl.lodz.p.io.backend.event.management.entity.*;
import pl.lodz.p.io.backend.event.management.mapper.EventManagementMapper;
import pl.lodz.p.io.backend.event.management.model.EventStatus;
import pl.lodz.p.io.backend.event.management.model.RoleInEvent;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.identity_provider.model.UserRole;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class EventManagementMapperTest {

    private static final Instant NOW_INSTANT = Instant.parse("2026-06-15T12:00:00Z");
    private static final LocalDateTime NOW = LocalDateTime.ofInstant(NOW_INSTANT, ZoneOffset.UTC);
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW_INSTANT, ZoneOffset.UTC);

    private EventManagementMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new EventManagementMapper(FIXED_CLOCK);
    }

    @Test
    void toEventDetailsResponseMapsBasicEventFields() {
        UUID eventId = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-06-01T10:00:00Z");
        Instant updatedAt = Instant.parse("2026-06-02T10:00:00Z");
        EventEntity event = EventEntity.builder()
                .id(eventId)
                .createdAt(createdAt)
                .updatedAt(updatedAt)
                .name("Konferencja EduEvent")
                .description("Opis wydarzenia")
                .status(EventStatus.PUBLISHED)
                .build();

        EventDetailsResponse response = mapper.toEventDetailsResponse(event);

        assertThat(response.id()).isEqualTo(eventId);
        assertThat(response.name()).isEqualTo("Konferencja EduEvent");
        assertThat(response.description()).isEqualTo("Opis wydarzenia");
        assertThat(response.status()).isEqualTo(EventStatus.PUBLISHED);
        assertThat(response.createdAt()).isEqualTo(createdAt);
        assertThat(response.updatedAt()).isEqualTo(updatedAt);
    }

    @Test
    void toEventDetailsResponseExtractsOrganizerRole() {
        Instant assignedAt = Instant.parse("2026-06-01T10:00:00Z");
        UserEntity organizerUser = user("Jan", "Kowalski", "jan@example.com");
        EventEntity event = baseEvent(EventStatus.DRAFT);
        event.setUserRoles(List.of(
                role(event, user("Anna", "Nowak", "anna@example.com"), RoleInEvent.EMPLOYEE, assignedAt),
                role(event, organizerUser, RoleInEvent.ORGANIZER, assignedAt)
        ));

        EventDetailsResponse response = mapper.toEventDetailsResponse(event);

        assertThat(response.organizer()).isEqualTo(new EventUserResponse(
                organizerUser.getId(),
                "Jan",
                "Kowalski",
                "jan@example.com",
                RoleInEvent.ORGANIZER,
                assignedAt
        ));
    }

    @Test
    void toEventDetailsResponseFiltersAndSortsHelpersAlphabetically() {
        Instant assignedAt = Instant.parse("2026-06-01T10:00:00Z");
        EventEntity event = baseEvent(EventStatus.DRAFT);
        event.setUserRoles(List.of(
                role(event, user("Zofia", "Zielińska", "zofia@example.com"), RoleInEvent.EMPLOYEE, assignedAt),
                role(event, user("Jan", "Kowalski", "jan@example.com"), RoleInEvent.ORGANIZER, assignedAt),
                role(event, user("Anna", "Adamczyk", "anna@example.com"), RoleInEvent.EMPLOYEE, assignedAt)
        ));

        EventDetailsResponse response = mapper.toEventDetailsResponse(event);

        assertThat(response.helpers())
                .extracting(EventUserResponse::email, EventUserResponse::role)
                .containsExactly(
                        Tuple.tuple("anna@example.com", RoleInEvent.EMPLOYEE),
                        Tuple.tuple("zofia@example.com", RoleInEvent.EMPLOYEE)
                );
    }

    @Test
    void toEventDetailsResponseDeduplicatesAndSortsTagsCaseInsensitively() {
        EventEntity event = baseEvent(EventStatus.PUBLISHED);
        TagEntity tagJava = TagEntity.builder().id(UUID.randomUUID()).name("Java").build();
        TagEntity tagAi = TagEntity.builder().id(UUID.randomUUID()).name("ai").build();
        event.setEventTags(List.of(
                EventTagEntity.builder().id(UUID.randomUUID()).event(event).tag(tagJava).build(),
                EventTagEntity.builder().id(UUID.randomUUID()).event(event).tag(tagAi).build(),
                EventTagEntity.builder().id(UUID.randomUUID()).event(event).tag(tagJava).build()
        ));

        EventDetailsResponse response = mapper.toEventDetailsResponse(event);

        assertThat(response.tags())
                .extracting(TagResponse::id, TagResponse::name)
                .containsExactly(
                        Tuple.tuple(tagAi.getId(), "ai"),
                        Tuple.tuple(tagJava.getId(), "Java")
                );
    }

    @Test
    void toEventDetailsResponseSortsTermsChronologically() {
        EventEntity event = baseEvent(EventStatus.PUBLISHED);
        EventTermEntity day2 = term(event, "Dzień 2", NOW.plusDays(6), NOW.plusDays(6).plusHours(8));
        EventTermEntity day1 = term(event, "Dzień 1", NOW.plusDays(5), NOW.plusDays(5).plusHours(8));
        event.setTerms(List.of(day2, day1));

        EventDetailsResponse response = mapper.toEventDetailsResponse(event);

        assertThat(response.terms())
                .extracting(EventTermResponse::id, EventTermResponse::name)
                .containsExactly(
                        Tuple.tuple(day1.getId(), "Dzień 1"),
                        Tuple.tuple(day2.getId(), "Dzień 2")
                );
    }

    @Test
    void toEventTermResponseMapsFieldsAndSortsTicketTypesByName() {
        EventEntity event = baseEvent(EventStatus.PUBLISHED);
        Instant createdAt = Instant.parse("2026-06-01T10:00:00Z");
        Instant updatedAt = Instant.parse("2026-06-02T10:00:00Z");
        LocalDateTime start = LocalDateTime.of(2026, 6, 20, 9, 0);
        LocalDateTime end = LocalDateTime.of(2026, 6, 20, 17, 0);
        LocalDateTime registrationEnd = LocalDateTime.of(2026, 6, 19, 23, 59);

        EventTermEntity term = EventTermEntity.builder()
                .id(UUID.randomUUID())
                .createdAt(createdAt)
                .updatedAt(updatedAt)
                .event(event)
                .name("Dzień 1")
                .description("Opis terminu")
                .location("Aula A")
                .start(start)
                .end(end)
                .seatLimit(200)
                .registrationEnd(registrationEnd)
                .build();

        term.setTicketTypes(List.of(
                EventTermTicketTypeEntity.builder()
                        .id(UUID.randomUUID())
                        .eventTerm(term)
                        .name("VIP")
                        .price(199.5f)
                        .available(true)
                        .build(),
                EventTermTicketTypeEntity.builder()
                        .id(UUID.randomUUID())
                        .eventTerm(term)
                        .name("student")
                        .price(0.0f)
                        .available(false)
                        .build()
        ));

        EventTermResponse response = mapper.toEventTermResponse(term);

        assertThat(response.id()).isEqualTo(term.getId());
        assertThat(response.eventId()).isEqualTo(event.getId());
        assertThat(response.name()).isEqualTo("Dzień 1");
        assertThat(response.description()).isEqualTo("Opis terminu");
        assertThat(response.location()).isEqualTo("Aula A");
        assertThat(response.start()).isEqualTo(start);
        assertThat(response.end()).isEqualTo(end);
        assertThat(response.seatLimit()).isEqualTo(200);
        assertThat(response.registrationEnd()).isEqualTo(registrationEnd);
        assertThat(response.createdAt()).isEqualTo(createdAt);
        assertThat(response.updatedAt()).isEqualTo(updatedAt);
        assertThat(response.ticketTypes())
                .extracting(TicketTypeResponse::name, TicketTypeResponse::price, TicketTypeResponse::available)
                .containsExactly(
                        Tuple.tuple("student", 0.0f, false),
                        Tuple.tuple("VIP", 199.5f, true)
                );
    }

    @Test
    void toTicketTypeResponseMapsAllFields() {
        EventTermEntity term = term(baseEvent(EventStatus.DRAFT), "Termin", NOW.plusDays(1), NOW.plusDays(1).plusHours(2));
        EventTermTicketTypeEntity ticketType = EventTermTicketTypeEntity.builder()
                .id(UUID.randomUUID())
                .eventTerm(term)
                .name("Normalny")
                .price(49.99f)
                .available(true)
                .build();

        TicketTypeResponse response = mapper.toTicketTypeResponse(ticketType);

        assertThat(response).isEqualTo(new TicketTypeResponse(
                ticketType.getId(),
                term.getId(),
                "Normalny",
                49.99f,
                true
        ));
    }

    @Test
    void toTagResponseMapsIdAndName() {
        TagEntity tag = TagEntity.builder().id(UUID.randomUUID()).name("Spring").build();

        TagResponse response = mapper.toTagResponse(tag);

        assertThat(response).isEqualTo(new TagResponse(tag.getId(), "Spring"));
    }

    @Test
    void toEventUserResponseMapsUserAndRoleFields() {
        Instant assignedAt = Instant.parse("2026-06-05T08:30:00Z");
        UserEntity helper = user("Marek", "Nowak", "marek@example.com");
        UserRoleInEventEntity userRole = role(baseEvent(EventStatus.DRAFT), helper, RoleInEvent.EMPLOYEE, assignedAt);

        EventUserResponse response = mapper.toEventUserResponse(userRole);

        assertThat(response).isEqualTo(new EventUserResponse(
                helper.getId(),
                "Marek",
                "Nowak",
                "marek@example.com",
                RoleInEvent.EMPLOYEE,
                assignedAt
        ));
    }

    @Test
    void toEventSummaryResponseExtractsOrganizerIdAndTermsCount() {
        UserEntity organizerUser = user("Jan", "Kowalski", "jan@example.com");
        EventEntity event = baseEvent(EventStatus.DRAFT);
        event.setUserRoles(List.of(role(event, organizerUser, RoleInEvent.ORGANIZER, NOW_INSTANT)));
        event.setTerms(List.of(
                term(event, "T1", NOW.plusDays(1), NOW.plusDays(1).plusHours(2)),
                term(event, "T2", NOW.plusDays(2), NOW.plusDays(2).plusHours(2))
        ));

        EventSummaryResponse summary = mapper.toEventSummaryResponse(event);

        assertThat(summary.organizerId()).isEqualTo(organizerUser.getId());
        assertThat(summary.termsCount()).isEqualTo(2);
    }

    @Test
    void toEventSummaryResponsePicksNearestUpcomingTermStart() {
        EventEntity event = baseEvent(EventStatus.PUBLISHED);
        LocalDateTime pastStart = NOW.minusDays(5);
        LocalDateTime nearestUpcomingStart = NOW.plusDays(1);
        LocalDateTime farUpcomingStart = NOW.plusDays(10);
        event.setTerms(List.of(
                term(event, "Past", pastStart, pastStart.plusHours(2)),
                term(event, "Far", farUpcomingStart, farUpcomingStart.plusHours(2)),
                term(event, "Nearest", nearestUpcomingStart, nearestUpcomingStart.plusHours(2))
        ));

        EventSummaryResponse summary = mapper.toEventSummaryResponse(event);

        assertThat(summary.nearestTermStart()).isEqualTo(nearestUpcomingStart);
    }

    @Test
    void toEventSummaryResponseTreatsTermStartingExactlyNowAsUpcoming() {
        EventEntity event = baseEvent(EventStatus.PUBLISHED);
        event.setTerms(List.of(
                term(event, "Now", NOW, NOW.plusHours(2)),
                term(event, "Later", NOW.plusDays(3), NOW.plusDays(3).plusHours(2))
        ));

        EventSummaryResponse summary = mapper.toEventSummaryResponse(event);

        assertThat(summary.nearestTermStart()).isEqualTo(NOW);
    }

    @Test
    void toEventSummaryResponseFallsBackToLatestPastTermWhenAllTermsEnded() {
        EventEntity event = baseEvent(EventStatus.ARCHIVED);
        LocalDateTime olderPast = NOW.minusDays(30);
        LocalDateTime newerPast = NOW.minusDays(5);
        event.setTerms(List.of(
                term(event, "Older", olderPast, olderPast.plusHours(2)),
                term(event, "Newer", newerPast, newerPast.plusHours(2))
        ));

        EventSummaryResponse summary = mapper.toEventSummaryResponse(event);

        assertThat(summary.nearestTermStart()).isEqualTo(newerPast);
    }

    @Test
    void toEventSummaryResponseReturnsNullNearestTermStartWhenNoTerms() {
        EventEntity event = baseEvent(EventStatus.DRAFT);

        EventSummaryResponse summary = mapper.toEventSummaryResponse(event);

        assertThat(summary.termsCount()).isZero();
        assertThat(summary.nearestTermStart()).isNull();
    }

    @Test
    void toEventSummaryResponseReturnsNullForNullInput() {
        assertThat(mapper.toEventSummaryResponse(null)).isNull();
    }

    @Test
    void toEventDetailsResponseReturnsNullForNullInput() {
        assertThat(mapper.toEventDetailsResponse(null)).isNull();
    }

    @Test
    void toEventTermResponseReturnsNullForNullInput() {
        assertThat(mapper.toEventTermResponse(null)).isNull();
    }

    @Test
    void toTicketTypeResponseReturnsNullForNullInput() {
        assertThat(mapper.toTicketTypeResponse(null)).isNull();
    }

    @Test
    void toTagResponseReturnsNullForNullInput() {
        assertThat(mapper.toTagResponse(null)).isNull();
    }

    @Test
    void toEventUserResponseReturnsNullForNullInput() {
        assertThat(mapper.toEventUserResponse(null)).isNull();
    }

    @Test
    void toEventSummaryResponsesReturnsEmptyListForNullInput() {
        assertThat(mapper.toEventSummaryResponses(null)).isEmpty();
    }

    @Test
    void toTagResponsesReturnsEmptyListForNullInput() {
        assertThat(mapper.toTagResponses(null)).isEmpty();
    }

    @Test
    void toEventUserResponsesReturnsEmptyListForNullInput() {
        assertThat(mapper.toEventUserResponses(null)).isEmpty();
    }

    private EventEntity baseEvent(EventStatus status) {
        return EventEntity.builder()
                .id(UUID.randomUUID())
                .name("Wydarzenie")
                .status(status)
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

    private UserRoleInEventEntity role(EventEntity event, UserEntity user, RoleInEvent role, Instant createdAt) {
        return UserRoleInEventEntity.builder()
                .id(UUID.randomUUID())
                .createdAt(createdAt)
                .user(user)
                .event(event)
                .role(role)
                .build();
    }

    private EventTermEntity term(EventEntity event, String name, LocalDateTime start, LocalDateTime end) {
        return EventTermEntity.builder()
                .id(UUID.randomUUID())
                .event(event)
                .name(name)
                .location("Sala 1")
                .start(start)
                .end(end)
                .seatLimit(50)
                .build();
    }
}
