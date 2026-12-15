package pl.lodz.p.io.backend.notification.request.firebase_notification;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import pl.lodz.p.io.backend.notification.model.NotificationPayload;
import pl.lodz.p.io.backend.notification.validation.NotificationContentValidation;
import pl.lodz.p.io.backend.notification.validation.NotificationTitleValidation;

import java.util.UUID;

@Builder
public record DeliverToSingleUserRequest(
        @NotNull UUID userId,
        @NotificationTitleValidation String title,
        @NotificationContentValidation String content,
        NotificationPayload payload,
        String clickUrl
) {
}
