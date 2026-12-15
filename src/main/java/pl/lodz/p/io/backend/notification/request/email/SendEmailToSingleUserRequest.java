package pl.lodz.p.io.backend.notification.request.email;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import pl.lodz.p.io.backend.notification.model.EmailContent;

import java.util.UUID;

@Builder
public record SendEmailToSingleUserRequest(
        @NotNull UUID userId,
        @NotNull EmailContent emailContent
) {
}
