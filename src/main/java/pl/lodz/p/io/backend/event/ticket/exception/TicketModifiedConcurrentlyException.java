package pl.lodz.p.io.backend.event.ticket.exception;

import pl.lodz.p.io.backend.common.ApplicationException;

import java.util.UUID;

public class TicketModifiedConcurrentlyException extends ApplicationException {

    public TicketModifiedConcurrentlyException(UUID ticketId) {
        super(String.format("Ticket was modified concurrently: %s.", ticketId));
    }

}