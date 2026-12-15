package pl.lodz.p.io.backend.event.management.dto.response;

import pl.lodz.p.io.backend.event.management.model.EventStatus;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record EventSummaryResponse(
        UUID id,
        String name,
        String description,
        EventStatus status,
        UUID organizerId,
        List<TagResponse> tags,
        int termsCount,
        LocalDateTime nearestTermStart,
        Instant createdAt,
        Instant updatedAt
) {
}
