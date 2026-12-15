package pl.lodz.p.io.backend.event.management.exception;

import pl.lodz.p.io.backend.common.NotFoundException;

import java.util.UUID;

public class EventNotFoundException extends NotFoundException {
    public EventNotFoundException(UUID eventId) {
        super(String.format("Event with id %s not found.", eventId));
    }
}
