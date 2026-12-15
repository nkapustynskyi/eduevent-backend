package pl.lodz.p.io.backend.notification.request.notification;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;

import java.util.UUID;

@Builder
public record MarkNotificationAsReadRequest(
        @NotNull UUID notificationId
) {
}
