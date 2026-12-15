package pl.lodz.p.io.backend.event.management.dto.response;

import java.util.UUID;

public record TagResponse(
        UUID id,
        String name
) {
}
