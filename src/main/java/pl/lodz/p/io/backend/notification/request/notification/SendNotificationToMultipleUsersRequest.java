package pl.lodz.p.io.backend.notification.request.notification;

import jakarta.validation.constraints.NotEmpty;
import lombok.Builder;
import pl.lodz.p.io.backend.notification.validation.NotificationContentValidation;
import pl.lodz.p.io.backend.notification.validation.NotificationTitleValidation;

import java.util.List;
import java.util.UUID;

@Builder
public record SendNotificationToMultipleUsersRequest(
      @NotEmpty List<UUID> usersIds,
      @NotificationTitleValidation String title,
      @NotificationContentValidation String content
) {
}
