package pl.lodz.p.io.backend.event.management.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pl.lodz.p.io.backend.common.ForbiddenException;
import pl.lodz.p.io.backend.common.UnauthorizedException;
import pl.lodz.p.io.backend.event.management.entity.EventEntity;
import pl.lodz.p.io.backend.event.management.exception.InvalidEventDataException;
import pl.lodz.p.io.backend.event.management.model.EventStatus;
import pl.lodz.p.io.backend.event.management.model.RoleInEvent;
import pl.lodz.p.io.backend.event.management.repository.UserRoleInEventEntityRepository;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.identity_provider.service.CurrentUserProvider;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class EventAccessValidator {

    private final CurrentUserProvider currentUserProvider;
    private final UserRoleInEventEntityRepository userRoleInEventRepository;

    public UserEntity requireAuthenticatedUser() {
        if (!currentUserProvider.isAuthenticated()) {
            throw new UnauthorizedException("Authentication is required to perform this operation");
        }
        return currentUserProvider.getCurrentUser()
                .orElseThrow(() -> new UnauthorizedException("Authenticated user context is unavailable"));
    }

    public void requireAdmin() {
        if (!currentUserProvider.isAuthenticated()) {
            throw new UnauthorizedException("Authentication is required to perform this operation");
        }
        if (!currentUserProvider.isAdmin()) {
            throw new ForbiddenException("Administrator privileges are required to perform this operation");
        }
    }

    public UserEntity requireOrganizer(UUID eventId) {
        UserEntity actor = requireAuthenticatedUser();
        if (!isOrganizer(eventId, actor.getId())) {
            throw new ForbiddenException("Only the event organizer can perform this operation");
        }
        return actor;
    }

    public UserEntity requireOrganizer(EventEntity event) {
        Objects.requireNonNull(event, "Event must not be null");
        return requireOrganizer(event.getId());
    }

    public void requireCanViewEvent(EventEntity event) {
        Objects.requireNonNull(event, "Event must not be null");
        if (event.getStatus() == EventStatus.PUBLISHED) {
            return;
        }
        UserEntity actor = requireAuthenticatedUser();
        if (isCurrentUserAdmin() || isOrganizer(event.getId(), actor.getId()) || isEmployee(event.getId(), actor.getId())) {
            return;
        }
        throw new ForbiddenException("You do not have permission to view this event");
    }

    public void requireCanViewHelpers(UUID eventId) {
        UserEntity actor = requireAuthenticatedUser();
        if (isCurrentUserAdmin() || isOrganizer(eventId, actor.getId()) || isEmployee(eventId, actor.getId())) {
            return;
        }
        throw new ForbiddenException("You do not have permission to view helpers for this event");
    }

    public void requireCanViewHelpers(EventEntity event) {
        Objects.requireNonNull(event, "Event must not be null");
        requireCanViewHelpers(event.getId());
    }

    public boolean hasRole(UUID eventId, UUID userId, RoleInEvent role) {
        if (eventId == null || userId == null || role == null) {
            return false;
        }
        return userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, userId, role);
    }

    public boolean isOrganizer(UUID eventId, UUID userId) {
        return hasRole(eventId, userId, RoleInEvent.ORGANIZER);
    }

    public boolean isEmployee(UUID eventId, UUID userId) {
        return hasRole(eventId, userId, RoleInEvent.EMPLOYEE);
    }

    public boolean isCurrentUserAdmin() {
        return currentUserProvider.isAuthenticated() && currentUserProvider.isAdmin();
    }

    public void validateTermDates(LocalDateTime start, LocalDateTime end, LocalDateTime registrationEnd) {
        if (start == null || end == null) {
            throw new InvalidEventDataException("Term start and end dates are required");
        }
        if (!end.isAfter(start)) {
            throw new InvalidEventDataException("Term end date must be after start date");
        }
        if (registrationEnd != null && registrationEnd.isAfter(end)) {
            throw new InvalidEventDataException("Registration end date cannot be after term end date");
        }
    }

    public void validateTicketPrice(Float price) {
        if (price == null || !Float.isFinite(price) || price < 0f) {
            throw new InvalidEventDataException("Ticket price must be a finite non-negative number");
        }
    }
}
