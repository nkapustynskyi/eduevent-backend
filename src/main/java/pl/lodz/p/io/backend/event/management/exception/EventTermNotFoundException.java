package pl.lodz.p.io.backend.event.management.exception;

import pl.lodz.p.io.backend.common.NotFoundException;

import java.util.UUID;

public class EventTermNotFoundException extends NotFoundException {
    public EventTermNotFoundException(UUID termId) {
        super(String.format("Event term with id %s not found.", termId));
    }
}
