package pl.lodz.p.io.backend.event.management;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.lodz.p.io.backend.common.ForbiddenException;
import pl.lodz.p.io.backend.common.UnauthorizedException;
import pl.lodz.p.io.backend.event.management.entity.EventEntity;
import pl.lodz.p.io.backend.event.management.exception.InvalidEventDataException;
import pl.lodz.p.io.backend.event.management.model.EventStatus;
import pl.lodz.p.io.backend.event.management.model.RoleInEvent;
import pl.lodz.p.io.backend.event.management.repository.UserRoleInEventEntityRepository;
import pl.lodz.p.io.backend.event.management.service.impl.EventAccessValidator;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.identity_provider.model.UserRole;
import pl.lodz.p.io.backend.identity_provider.service.CurrentUserProvider;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventAccessValidatorTest {

    private static final LocalDateTime TERM_START = LocalDateTime.of(2026, 7, 1, 10, 0);
    private static final LocalDateTime TERM_END = LocalDateTime.of(2026, 7, 1, 12, 0);

    @Mock
    private CurrentUserProvider currentUserProvider;

    @Mock
    private UserRoleInEventEntityRepository userRoleInEventRepository;

    private EventAccessValidator validator;

    private UUID eventId;
    private UserEntity regularUser;
    private UserEntity adminUser;

    @BeforeEach
    void setUp() {
        validator = new EventAccessValidator(currentUserProvider, userRoleInEventRepository);
        eventId = UUID.randomUUID();
        regularUser = UserEntity.builder()
                .id(UUID.randomUUID())
                .firstName("Jan")
                .lastName("Kowalski")
                .email("jan@example.com")
                .photoUrl("https://example.com/avatar.png")
                .passwordHash("hash")
                .role(UserRole.UNIT)
                .enabled(true)
                .build();
        adminUser = UserEntity.builder()
                .id(UUID.randomUUID())
                .firstName("Admin")
                .lastName("System")
                .email("admin@example.com")
                .photoUrl("https://example.com/avatar.png")
                .passwordHash("hash")
                .role(UserRole.ADMIN)
                .enabled(true)
                .build();
    }

    @Test
    void requireAuthenticatedUserReturnsUserWhenAuthenticated() {
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.of(regularUser));

        assertThat(validator.requireAuthenticatedUser()).isSameAs(regularUser);
    }

    @Test
    void requireAuthenticatedUserThrowsUnauthorizedWhenNotAuthenticated() {
        when(currentUserProvider.isAuthenticated()).thenReturn(false);

        assertThatThrownBy(validator::requireAuthenticatedUser)
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void requireAuthenticatedUserThrowsUnauthorizedWhenUserMissing() {
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.empty());

        assertThatThrownBy(validator::requireAuthenticatedUser)
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void requireAdminSucceedsForAuthenticatedAdmin() {
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.isAdmin()).thenReturn(true);

        assertThatCode(validator::requireAdmin).doesNotThrowAnyException();
    }

    @Test
    void requireAdminThrowsUnauthorizedForGuest() {
        when(currentUserProvider.isAuthenticated()).thenReturn(false);

        assertThatThrownBy(validator::requireAdmin)
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void requireAdminThrowsForbiddenForNonAdmin() {
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.isAdmin()).thenReturn(false);

        assertThatThrownBy(validator::requireAdmin)
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void requireOrganizerReturnsActorWhenUserHasOrganizerRole() {
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.of(regularUser));
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, regularUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(true);

        assertThat(validator.requireOrganizer(eventId)).isSameAs(regularUser);
    }

    @Test
    void requireOrganizerThrowsUnauthorizedForGuest() {
        when(currentUserProvider.isAuthenticated()).thenReturn(false);

        assertThatThrownBy(() -> validator.requireOrganizer(eventId))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void requireOrganizerThrowsForbiddenForNonOrganizer() {
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.of(regularUser));
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, regularUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(false);

        assertThatThrownBy(() -> validator.requireOrganizer(eventId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void requireOrganizerThrowsForbiddenForAdminWithoutOrganizerRole() {
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.of(adminUser));
        lenient().when(currentUserProvider.isAdmin()).thenReturn(true);
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, adminUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(false);

        assertThatThrownBy(() -> validator.requireOrganizer(eventId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void requireCanViewEventAllowsGuestForPublishedEventWithoutCheckingAuth() {
        EventEntity published = eventWithStatus(EventStatus.PUBLISHED);

        assertThatCode(() -> validator.requireCanViewEvent(published)).doesNotThrowAnyException();
        verifyNoInteractions(currentUserProvider, userRoleInEventRepository);
    }

    @ParameterizedTest
    @EnumSource(value = EventStatus.class, names = {"DRAFT", "CANCELLED", "ARCHIVED"})
    void requireCanViewEventRejectsGuestForNonPublishedEvents(EventStatus status) {
        EventEntity event = eventWithStatus(status);
        when(currentUserProvider.isAuthenticated()).thenReturn(false);

        assertThatThrownBy(() -> validator.requireCanViewEvent(event))
                .isInstanceOf(UnauthorizedException.class);
    }

    @ParameterizedTest
    @EnumSource(value = EventStatus.class, names = {"DRAFT", "CANCELLED", "ARCHIVED"})
    void requireCanViewEventRejectsUnrelatedUserForNonPublishedEvents(EventStatus status) {
        EventEntity event = eventWithStatus(status);
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.of(regularUser));
        when(currentUserProvider.isAdmin()).thenReturn(false);
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, regularUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(false);
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, regularUser.getId(), RoleInEvent.EMPLOYEE))
                .thenReturn(false);

        assertThatThrownBy(() -> validator.requireCanViewEvent(event))
                .isInstanceOf(ForbiddenException.class);
    }

    @ParameterizedTest
    @EnumSource(value = EventStatus.class, names = {"DRAFT", "CANCELLED", "ARCHIVED"})
    void requireCanViewEventAllowsAdminForNonPublishedEvents(EventStatus status) {
        EventEntity event = eventWithStatus(status);
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.of(adminUser));
        when(currentUserProvider.isAdmin()).thenReturn(true);

        assertThatCode(() -> validator.requireCanViewEvent(event)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @EnumSource(value = EventStatus.class, names = {"DRAFT", "CANCELLED", "ARCHIVED"})
    void requireCanViewEventAllowsOrganizerForNonPublishedEvents(EventStatus status) {
        EventEntity event = eventWithStatus(status);
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.of(regularUser));
        when(currentUserProvider.isAdmin()).thenReturn(false);
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, regularUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(true);

        assertThatCode(() -> validator.requireCanViewEvent(event)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @EnumSource(value = EventStatus.class, names = {"DRAFT", "CANCELLED", "ARCHIVED"})
    void requireCanViewEventAllowsEmployeeForNonPublishedEvents(EventStatus status) {
        EventEntity event = eventWithStatus(status);
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.of(regularUser));
        when(currentUserProvider.isAdmin()).thenReturn(false);
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, regularUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(false);
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, regularUser.getId(), RoleInEvent.EMPLOYEE))
                .thenReturn(true);

        assertThatCode(() -> validator.requireCanViewEvent(event)).doesNotThrowAnyException();
    }

    @Test
    void requireCanViewHelpersThrowsUnauthorizedForGuest() {
        when(currentUserProvider.isAuthenticated()).thenReturn(false);

        assertThatThrownBy(() -> validator.requireCanViewHelpers(eventId))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void requireCanViewHelpersThrowsForbiddenForUnrelatedUser() {
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.of(regularUser));
        when(currentUserProvider.isAdmin()).thenReturn(false);
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, regularUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(false);
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, regularUser.getId(), RoleInEvent.EMPLOYEE))
                .thenReturn(false);

        assertThatThrownBy(() -> validator.requireCanViewHelpers(eventId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void requireCanViewHelpersAllowsAdmin() {
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.of(adminUser));
        when(currentUserProvider.isAdmin()).thenReturn(true);

        assertThatCode(() -> validator.requireCanViewHelpers(eventId)).doesNotThrowAnyException();
    }

    @Test
    void requireCanViewHelpersAllowsOrganizer() {
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.of(regularUser));
        when(currentUserProvider.isAdmin()).thenReturn(false);
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, regularUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(true);

        assertThatCode(() -> validator.requireCanViewHelpers(eventId)).doesNotThrowAnyException();
    }

    @Test
    void requireCanViewHelpersAllowsEmployee() {
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.of(regularUser));
        when(currentUserProvider.isAdmin()).thenReturn(false);
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, regularUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(false);
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, regularUser.getId(), RoleInEvent.EMPLOYEE))
                .thenReturn(true);

        assertThatCode(() -> validator.requireCanViewHelpers(eventId)).doesNotThrowAnyException();
    }

    @Test
    void validateTermDatesAcceptsNullRegistrationEnd() {
        assertThatCode(() -> validator.validateTermDates(TERM_START, TERM_END, null))
                .doesNotThrowAnyException();
    }

    @Test
    void validateTermDatesAcceptsRegistrationEndBeforeStart() {
        assertThatCode(() -> validator.validateTermDates(TERM_START, TERM_END, TERM_START.minusHours(1)))
                .doesNotThrowAnyException();
    }

    @Test
    void validateTermDatesAcceptsRegistrationEndEqualToEnd() {
        assertThatCode(() -> validator.validateTermDates(TERM_START, TERM_END, TERM_END))
                .doesNotThrowAnyException();
    }

    @Test
    void validateTermDatesRejectsNullStart() {
        assertThatThrownBy(() -> validator.validateTermDates(null, TERM_END, null))
                .isInstanceOf(InvalidEventDataException.class);
    }

    @Test
    void validateTermDatesRejectsNullEnd() {
        assertThatThrownBy(() -> validator.validateTermDates(TERM_START, null, null))
                .isInstanceOf(InvalidEventDataException.class);
    }

    @Test
    void validateTermDatesRejectsEndEqualToStart() {
        assertThatThrownBy(() -> validator.validateTermDates(TERM_START, TERM_START, null))
                .isInstanceOf(InvalidEventDataException.class);
    }

    @Test
    void validateTermDatesRejectsEndBeforeStart() {
        assertThatThrownBy(() -> validator.validateTermDates(TERM_END, TERM_START, null))
                .isInstanceOf(InvalidEventDataException.class);
    }

    @Test
    void validateTermDatesRejectsRegistrationEndAfterEnd() {
        assertThatThrownBy(() -> validator.validateTermDates(TERM_START, TERM_END, TERM_END.plusSeconds(1)))
                .isInstanceOf(InvalidEventDataException.class);
    }

    @ParameterizedTest
    @ValueSource(floats = {0.0f, 0.01f, 49.99f, 1000.0f})
    void validateTicketPriceAcceptsFiniteNonNegativeValues(float price) {
        assertThatCode(() -> validator.validateTicketPrice(price)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(floats = {-0.01f, -100.0f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY})
    void validateTicketPriceRejectsNegativeAndNonFiniteValues(float price) {
        assertThatThrownBy(() -> validator.validateTicketPrice(price))
                .isInstanceOf(InvalidEventDataException.class);
    }

    @Test
    void validateTicketPriceRejectsNull() {
        assertThatThrownBy(() -> validator.validateTicketPrice(null))
                .isInstanceOf(InvalidEventDataException.class);
    }

    private EventEntity eventWithStatus(EventStatus status) {
        return EventEntity.builder()
                .id(eventId)
                .name("Test Event")
                .status(status)
                .build();
    }
}
