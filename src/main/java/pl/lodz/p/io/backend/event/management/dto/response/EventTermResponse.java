package pl.lodz.p.io.backend.event.management.dto.response;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record EventTermResponse(
        UUID id,
        UUID eventId,
        String name,
        String description,
        String location,
        LocalDateTime start,
        LocalDateTime end,
        int seatLimit,
        LocalDateTime registrationEnd,
        List<TicketTypeResponse> ticketTypes,
        Instant createdAt,
        Instant updatedAt
) {
}
