package pl.lodz.p.io.backend.notification.request.email;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import pl.lodz.p.io.backend.notification.model.EmailContent;

import java.util.List;

@Builder
public record SendEmailToMultipleAddressesRequest(
        @NotNull List<@Email String> emailAddresses,
        @NotNull EmailContent emailContent
) {
}
