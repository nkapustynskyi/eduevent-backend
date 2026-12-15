package pl.lodz.p.io.backend.event.management.exception;

public class TermLimitExceededException extends EventManagementConflictException {
    public TermLimitExceededException(String message) {
        super(message);
    }
}
