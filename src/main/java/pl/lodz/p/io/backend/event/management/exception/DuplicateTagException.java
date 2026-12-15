package pl.lodz.p.io.backend.event.management.exception;

public class DuplicateTagException extends EventManagementConflictException {
    public DuplicateTagException(String name) {
        super(String.format("Tag '%s' already exists.", name));
    }
}
