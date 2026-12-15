package pl.lodz.p.io.backend.notification;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pl.lodz.p.io.backend.BaseIntegrationTests;
import pl.lodz.p.io.backend.notification.repository.UserNotificationRepository;

import java.util.UUID;

public class InAppNotificationTests extends BaseIntegrationTests {

    @Autowired
    private UserNotificationRepository userNotificationRepository;

    @Test
    public void getAllUserNotificationsShouldReturnNotFound() {
        getRestTestClient().get().uri("/api/v1/notification/{id}", UUID.randomUUID())
                .exchange()
                .expectStatus()
                .isNotFound();
    }

}
