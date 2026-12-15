package pl.lodz.p.io.backend.notification.model;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import pl.lodz.p.io.backend.notification.validation.EmailBodyValidation;
import pl.lodz.p.io.backend.notification.validation.EmailTopicValidation;

import java.util.List;

@Builder
public record EmailContent(
        @EmailTopicValidation String topic,
        @EmailBodyValidation String body,
        @NotNull List<EmailAttachment> attachments
) {
    public EmailContent(
            String topic,
            String body
    ) {
        this(topic, body, List.of());
    }
}
