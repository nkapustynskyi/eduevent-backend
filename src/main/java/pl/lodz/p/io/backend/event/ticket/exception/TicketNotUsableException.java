package pl.lodz.p.io.backend.event.ticket.exception;

import pl.lodz.p.io.backend.common.ApplicationException;

import java.util.UUID;

public class TicketNotUsableException extends ApplicationException {

    public TicketNotUsableException(UUID ticketId) {
        super(String.format("Ticket is not usable for entry: %s.", ticketId));
    }

    private TicketNotUsableException(String message) {
        super(message);
    }

    public static TicketNotUsableException forUnpaidRegistration() {
        return new TicketNotUsableException("Ticket can only be generated for a paid registration.");
    }

}
