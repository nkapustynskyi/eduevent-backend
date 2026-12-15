package pl.lodz.p.io.backend.event.ticket.exception;

import pl.lodz.p.io.backend.common.NotFoundException;

import java.util.UUID;

public class TicketNotFoundException extends NotFoundException {

    public TicketNotFoundException(UUID ticketId) {
        super(String.format("Ticket not found: %s.", ticketId));
    }

    private TicketNotFoundException(String message) {
        super(message);
    }

    public static TicketNotFoundException forRegistration(UUID registrationId) {
        return new TicketNotFoundException(String.format("Ticket not found for registration: %s.", registrationId));
    }

}
