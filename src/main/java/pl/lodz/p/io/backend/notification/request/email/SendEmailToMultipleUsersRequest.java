package pl.lodz.p.io.backend.notification.request.email;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import pl.lodz.p.io.backend.notification.model.EmailContent;

import java.util.List;
import java.util.UUID;

@Builder
public record SendEmailToMultipleUsersRequest(
        @NotNull List<UUID> userIds,
        @NotNull EmailContent emailContent
) {
}
