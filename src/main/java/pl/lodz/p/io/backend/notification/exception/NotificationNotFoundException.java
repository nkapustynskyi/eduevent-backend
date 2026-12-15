package pl.lodz.p.io.backend.notification.exception;

import pl.lodz.p.io.backend.common.NotFoundException;

import java.util.UUID;

public class NotificationNotFoundException extends NotFoundException {
    public NotificationNotFoundException(UUID id) {
        super(String.format("Notification with id %s not found.", id));
    }
}
