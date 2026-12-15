package pl.lodz.p.io.backend.notification.configuration;

import jakarta.validation.constraints.Email;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "pl.lodz.p.io.backend.notification")
public class NotificationProperties {

    private Mail mail = new Mail();

    private Firebase firebase = new Firebase();

    @Getter
    @Setter
    public static class Mail {
        /**
         * Email address which will be visible as "from" in email message.
         */
        private @Email String senderAddress;
    }

    @Getter
    @Setter
    public static class Firebase {
        /**
         * Determines if should use mock or real firebase notification service.
         */
        private boolean useRealService = false;

        /**
         * Path to file containing Firebase API credentials
         */
        private Resource credentialsPath;
    }

}
