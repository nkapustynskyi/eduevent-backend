package pl.lodz.p.io.backend.event.management.exception;

import java.util.UUID;

public class TicketTypeInUseException extends EventManagementConflictException {
    public TicketTypeInUseException(UUID ticketTypeId) {
        super(String.format("Ticket type %s already has issued tickets and cannot be modified or deleted.", ticketTypeId));
    }
}
