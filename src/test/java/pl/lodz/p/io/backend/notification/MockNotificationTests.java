package pl.lodz.p.io.backend.notification;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import pl.lodz.p.io.backend.BaseTestcontainersTests;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.identity_provider.model.UserRole;
import pl.lodz.p.io.backend.identity_provider.repository.UserEntityRepository;
import pl.lodz.p.io.backend.identity_provider.service.CurrentUserProvider;
import pl.lodz.p.io.backend.identity_provider.service.UserService;
import pl.lodz.p.io.backend.notification.model.NotificationStatus;
import pl.lodz.p.io.backend.notification.repository.InAppNotificationEntityRepository;
import pl.lodz.p.io.backend.notification.repository.UserNotificationRepository;
import pl.lodz.p.io.backend.notification.request.notification.GetUnreadUserNotificationsRequest;
import pl.lodz.p.io.backend.notification.request.notification.GetUserNotificationsRequest;
import pl.lodz.p.io.backend.notification.request.notification.MarkNotificationAsReadRequest;
import pl.lodz.p.io.backend.notification.request.notification.SendNotificationToSingleUserRequest;
import pl.lodz.p.io.backend.notification.service.impl.SystemNotificationServiceImpl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.when;

@DataJpaTest
public class MockNotificationTests extends BaseTestcontainersTests {

    private static final BCryptPasswordEncoder bCryptPasswordEncoder = new BCryptPasswordEncoder();

    public static class UserEntityFactory {
        public static UserEntity user() {
            return UserEntity.builder()
                    .inAppNotifications(new ArrayList<>())
                    .rolesInEvents(new ArrayList<>())
                    .passwordResetTokens(new ArrayList<>())
                    .refreshTokens(new ArrayList<>())
                    .firstName("Alfredo").lastName("Dżungla")
                    .photoUrl("https://example.com/default-avatar.png")
                    .email("alfredo." + UUID.randomUUID().toString().substring(0, 6) + "@test.com" )
                    .passwordHash(bCryptPasswordEncoder.encode("Abc123!!"))
                    .role(UserRole.UNIT)
                    .enabled(true)
                    .build();
        }
    }

    @Autowired
    private InAppNotificationEntityRepository inAppNotificationEntityRepository;

    @Autowired
    private UserNotificationRepository userNotificationRepository;

    @Autowired
    private UserEntityRepository userRepository;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private CurrentUserProvider currentUserProvider;

    private SystemNotificationServiceImpl systemNotificationService;

    @BeforeEach
    void setUp() {
        systemNotificationService = new SystemNotificationServiceImpl(
                inAppNotificationEntityRepository,
                userNotificationRepository,
                userService,
                currentUserProvider
        );
    }

    @Test
    void sendSingleNotification() {
        UserEntity persistedUser = userRepository.saveAndFlush(UserEntityFactory.user());

        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.of(persistedUser));
        when(userService.getById(persistedUser.getId())).thenReturn(persistedUser);

        String notificationTitle = "Testowy komunikat";
        String notificationContent = "Czesc kolego mam dla ciebie CEBULARZ";

        systemNotificationService.sendNotificationToSingleUser(SendNotificationToSingleUserRequest.builder()
                .userId(persistedUser.getId())
                .title(notificationTitle)
                .content(notificationContent)
                .build()
        );

        var allNotifications = systemNotificationService.getAllUserNotifications(GetUserNotificationsRequest.builder()
                .userId(persistedUser.getId())
                .build()
        );
        var unreadNotifications = systemNotificationService.getUnreadUserNotifications(GetUnreadUserNotificationsRequest.builder()
                .userId(persistedUser.getId())
                .build()
        );
        var notificationEntity = allNotifications.getFirst().getNotification();
        Assertions.assertEquals(1, allNotifications.size());
        Assertions.assertEquals(1, unreadNotifications.size());

        Assertions.assertEquals(persistedUser.getId(), allNotifications.getFirst().getUser().getId());
        Assertions.assertEquals(NotificationStatus.SENT, allNotifications.getFirst().getStatus());
        Assertions.assertEquals(notificationTitle, notificationEntity.getTitle());
        Assertions.assertEquals(notificationContent, notificationEntity.getContent());

        Assertions.assertEquals(persistedUser.getId(), unreadNotifications.getFirst().getUser().getId());
        Assertions.assertEquals(notificationEntity.getId(), unreadNotifications.getFirst().getNotification().getId());

        systemNotificationService.markNotificationAsRead(MarkNotificationAsReadRequest.builder()
                .notificationId(notificationEntity.getId())
                .build()
        );

        allNotifications = systemNotificationService.getAllUserNotifications(GetUserNotificationsRequest.builder()
                .userId(persistedUser.getId())
                .build()
        );
        unreadNotifications = systemNotificationService.getUnreadUserNotifications(GetUnreadUserNotificationsRequest.builder()
                .userId(persistedUser.getId())
                .build()
        );

        Assertions.assertEquals(1, allNotifications.size());
        Assertions.assertEquals(notificationEntity.getId(), allNotifications.getFirst().getNotification().getId());
        Assertions.assertEquals(NotificationStatus.READ, allNotifications.getFirst().getStatus());

        Assertions.assertEquals(0, unreadNotifications.size());
    }
}
