package pl.lodz.p.io.backend.notification.configuration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import pl.lodz.p.io.backend.identity_provider.service.CurrentUserProvider;
import pl.lodz.p.io.backend.notification.repository.UserDeviceRepository;
import pl.lodz.p.io.backend.notification.service.PushNotificationService;
import pl.lodz.p.io.backend.notification.service.impl.FirebasePushNotificationServiceImpl;
import pl.lodz.p.io.backend.notification.service.impl.MockPushNotificationService;

import java.io.IOException;
import java.io.InputStream;

@Configuration
public class PushNotificationServiceConfig {

    @Bean
    @ConditionalOnProperty(prefix = "pl.lodz.p.io.backend.notification.firebase", name = "use-real-service", havingValue = "true")
    public FirebaseMessaging firebaseMessaging(
            NotificationProperties notificationProperties
    ) throws IOException {
        Resource credentialsResource = notificationProperties.getFirebase().getCredentialsPath();

        try (InputStream credentialsStream = credentialsResource.getInputStream()) {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(credentialsStream))
                    .build();

            FirebaseApp app = FirebaseApp.getApps().isEmpty()
                    ? FirebaseApp.initializeApp(options)
                    : FirebaseApp.getInstance();

            return FirebaseMessaging.getInstance(app);
        }
    }

    @Bean
    @ConditionalOnProperty(
            prefix = "pl.lodz.p.io.backend.notification.firebase",
            name = "use-real-service",
            havingValue = "true"
    )
    public PushNotificationService firebasePushNotificationService(
            FirebaseMessaging firebaseMessaging,
            UserDeviceRepository userDeviceRepository,
            ObjectMapper objectMapper,
            CurrentUserProvider currentUserProvider
    ) {
        return new FirebasePushNotificationServiceImpl(firebaseMessaging, userDeviceRepository, objectMapper, currentUserProvider);
    }

    @Bean
    @ConditionalOnMissingBean(PushNotificationService.class)
    public PushNotificationService mockPushNotificationService() {
        return new MockPushNotificationService();
    }
}
