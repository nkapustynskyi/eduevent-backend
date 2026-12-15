package pl.lodz.p.io.backend.notification.request.email;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import pl.lodz.p.io.backend.notification.model.EmailContent;

@Builder
public record SendEmailToSingleAddressRequest(
        @Email String emailAddress,
        @NotNull EmailContent emailContent
) {
}
