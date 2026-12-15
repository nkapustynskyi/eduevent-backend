package pl.lodz.p.io.backend.common;

public class ForbiddenException extends ApplicationException {

    public ForbiddenException(String message) {
        super(message);
    }

    public ForbiddenException(String message, Throwable cause) {
        super(message, cause);
    }
}
