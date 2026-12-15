package pl.lodz.p.io.backend.event.management.exception;

import pl.lodz.p.io.backend.common.ApplicationException;

public abstract class EventManagementConflictException extends ApplicationException {
    protected EventManagementConflictException(String message) {
        super(message);
    }
}
