package pl.lodz.p.io.backend.notification.exception;

import pl.lodz.p.io.backend.common.NotFoundException;

import java.util.UUID;

public class UserNotificationNotFoundException extends NotFoundException {
    public UserNotificationNotFoundException(UUID userId, UUID notificationId) {
        super(String.format("User with id %s did not receive notification with id %s.", userId, notificationId));
    }
}
