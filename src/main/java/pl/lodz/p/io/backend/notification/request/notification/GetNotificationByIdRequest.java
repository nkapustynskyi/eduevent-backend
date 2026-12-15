package pl.lodz.p.io.backend.notification.request.notification;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record GetNotificationByIdRequest(
        @NotNull UUID notificationId
        ) {
}
