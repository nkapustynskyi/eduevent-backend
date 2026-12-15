package pl.lodz.p.io.backend.event.attendance.dto;

import java.util.UUID;

import pl.lodz.p.io.backend.event.attendance.model.TicketCheckState;
import pl.lodz.p.io.backend.event.attendance.model.VerificationMethod;

public record TicketCheckDto(
    UUID id,
    TicketCheckState checkState,
    VerificationMethod method,
    UUID ticketId
) {
}
