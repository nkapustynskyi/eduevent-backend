package pl.lodz.p.io.backend.notification.request.firebase_notification;

import jakarta.validation.constraints.NotBlank;

public record RevokeDeviceRequest(
        @NotBlank String token
) {
}
