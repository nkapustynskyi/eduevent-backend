package pl.lodz.p.io.backend.notification.exception;

import pl.lodz.p.io.backend.notification.model.EmailContent;

public class UnableToSendNotificationException extends RuntimeException {
    public UnableToSendNotificationException(Throwable cause) {
        super(cause);
    }
}
