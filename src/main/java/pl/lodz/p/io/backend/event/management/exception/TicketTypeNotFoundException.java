package pl.lodz.p.io.backend.event.management.exception;

import pl.lodz.p.io.backend.common.NotFoundException;

import java.util.UUID;

public class TicketTypeNotFoundException extends NotFoundException {
    public TicketTypeNotFoundException(UUID ticketTypeId) {
        super(String.format("Ticket type with id %s not found.", ticketTypeId));
    }
}
