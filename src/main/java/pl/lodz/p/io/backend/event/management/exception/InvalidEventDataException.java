package pl.lodz.p.io.backend.event.management.exception;

import pl.lodz.p.io.backend.common.ApplicationException;

public class InvalidEventDataException extends ApplicationException {
    public InvalidEventDataException(String message) {
        super(message);
    }
}
