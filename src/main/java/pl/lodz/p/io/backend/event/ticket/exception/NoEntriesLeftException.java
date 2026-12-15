package pl.lodz.p.io.backend.event.ticket.exception;

import pl.lodz.p.io.backend.common.ApplicationException;

import java.util.UUID;

public class NoEntriesLeftException extends ApplicationException {

    public NoEntriesLeftException(UUID ticketId) {
        super(String.format("No entries left on ticket: %s.", ticketId));
    }

}
