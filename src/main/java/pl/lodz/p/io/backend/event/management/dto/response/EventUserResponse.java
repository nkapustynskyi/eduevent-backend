package pl.lodz.p.io.backend.event.management.dto.response;

import pl.lodz.p.io.backend.event.management.model.RoleInEvent;

import java.time.Instant;
import java.util.UUID;

public record EventUserResponse(
        UUID userId,
        String firstName,
        String lastName,
        String email,
        RoleInEvent role,
        Instant assignedAt
) {
}
