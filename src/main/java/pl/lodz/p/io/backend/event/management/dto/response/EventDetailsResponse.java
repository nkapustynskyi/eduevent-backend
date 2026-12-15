package pl.lodz.p.io.backend.event.management.dto.response;

import pl.lodz.p.io.backend.event.management.model.EventStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record EventDetailsResponse(
        UUID id,
        String name,
        String description,
        EventStatus status,
        EventUserResponse organizer,
        List<EventUserResponse> helpers,
        List<TagResponse> tags,
        List<EventTermResponse> terms,
        Instant createdAt,
        Instant updatedAt
) {
}
