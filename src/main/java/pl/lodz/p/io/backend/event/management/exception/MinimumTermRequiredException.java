package pl.lodz.p.io.backend.event.management.exception;

public class MinimumTermRequiredException extends EventManagementConflictException {
    public MinimumTermRequiredException(String message) {
        super(message);
    }
}
