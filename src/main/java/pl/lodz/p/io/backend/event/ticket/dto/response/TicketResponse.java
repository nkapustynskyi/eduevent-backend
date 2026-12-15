package pl.lodz.p.io.backend.event.ticket.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record TicketResponse(
        UUID id,
        String typeName,
        float price,
        Integer allowedEntries,
        int usedEntries,
        Integer availableEntries,
        String eventName,
        String eventTermName,
        String eventLocation,
        LocalDateTime eventStart,
        LocalDateTime eventEnd,
        String participantFirstName,
        String participantLastName,
        String participantEmail
) {
}
