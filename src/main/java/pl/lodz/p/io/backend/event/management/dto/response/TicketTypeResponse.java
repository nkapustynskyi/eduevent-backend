package pl.lodz.p.io.backend.event.management.dto.response;

import java.util.UUID;

public record TicketTypeResponse(
        UUID id,
        UUID eventTermId,
        String name,
        float price,
        boolean available
) {
}
