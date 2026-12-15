package pl.lodz.p.io.backend.event.management.exception;

public class InvalidEventStateException extends EventManagementConflictException {
    public InvalidEventStateException(String message) {
        super(message);
    }
}
