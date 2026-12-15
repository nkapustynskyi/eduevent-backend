package pl.lodz.p.io.backend.notification.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.firebase.messaging.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.identity_provider.service.CurrentUserProvider;
import pl.lodz.p.io.backend.notification.entity.UserDeviceEntity;
import pl.lodz.p.io.backend.notification.exception.UnableToSendNotificationException;
import pl.lodz.p.io.backend.notification.repository.UserDeviceRepository;
import pl.lodz.p.io.backend.notification.request.firebase_notification.*;
import pl.lodz.p.io.backend.notification.service.PushNotificationService;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
//@Service
//@ConditionalOnProperty(prefix = "pl.lodz.p.io.backend.notification.firebase", name = "use-real-service", havingValue = "true")
public class FirebasePushNotificationServiceImpl implements PushNotificationService {
    private final FirebaseMessaging firebaseMessaging;
    private final UserDeviceRepository userDeviceRepository;
    private final ObjectMapper objectMapper;
    private final CurrentUserProvider currentUserProvider;

    public FirebasePushNotificationServiceImpl(
            FirebaseMessaging firebaseMessaging,
            UserDeviceRepository userDeviceRepository,
            ObjectMapper objectMapper,
            CurrentUserProvider currentUserProvider
    ) {
        this.firebaseMessaging = firebaseMessaging;
        this.userDeviceRepository = userDeviceRepository;
        this.objectMapper = objectMapper;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    public void deliverToSingleUser(DeliverToSingleUserRequest request) {
        List<UserDeviceEntity> userDevices = userDeviceRepository.findAllByUser_Id(request.userId());

        Message.Builder messageBuilder = Message.builder()
                .setNotification(Notification.builder()
                        .setTitle(request.title())
                        .setBody(request.content())
                        .build()
                )
                .setWebpushConfig(WebpushConfig.builder()
                        .setNotification(WebpushNotification.builder()
                                .setTitle(request.title())
                                .setBody(request.content())
                                .build())
                        .putHeader("Urgency", "high")
                        .build()
                );


        if (request.clickUrl() != null && !request.clickUrl().isBlank()) {
            messageBuilder.putData("click_action", request.clickUrl());
        }

        if (request.payload() != null) {
            Map<String, String> payloadData = new HashMap<>();
            payloadData.put("payload_type", request.payload().getType());
            try {
                payloadData.put("payload", objectMapper.writeValueAsString(request.payload()));
            } catch (Exception e) {
                throw new UnableToSendNotificationException(e);
            }
            messageBuilder.putAllData(payloadData);
        }

        for (UserDeviceEntity userDevice : userDevices) {
            String token = userDevice.getToken();
            messageBuilder.setToken(token);
            try {
                firebaseMessaging.send(messageBuilder.build());
                userDevice.setLastUsedAt(Instant.now());
                userDeviceRepository.saveAndFlush(userDevice);
            } catch (FirebaseMessagingException ex) {
                if (ex.getMessagingErrorCode() == MessagingErrorCode.UNREGISTERED
                        || ex.getMessagingErrorCode() == MessagingErrorCode.INVALID_ARGUMENT) {
                    revokeDeviceByToken(token);
                }
                log.info("Revoked device with token {}", token);
            }
        }
    }

    @Override
    public void deliverToMultipleUsers(DeliverToMultipleUsersRequest request) {
        for (UUID userId : request.userIds()) {
            deliverToSingleUser(DeliverToSingleUserRequest.builder()
                    .userId(userId)
                    .title(request.title())
                    .content(request.content())
                    .payload(request.payload())
                    .clickUrl(request.clickUrl())
                    .build()
            );
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void registerDevice(RegisterDeviceRequest request) {
        log.info("Registering device with token {}", request.token());
        UserEntity currentUser = currentUserProvider.getCurrentUser().orElseThrow();
        UserDeviceEntity userDevice = UserDeviceEntity.builder()
                .user(currentUser)
                .token(request.token())
                .lastUsedAt(Instant.MIN)
                .build();
        userDeviceRepository.save(userDevice);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void revokeDevice(RevokeDeviceRequest request) {
        UserEntity currentUser = currentUserProvider.getCurrentUser().orElseThrow();
        userDeviceRepository.existsByUser_IdAndToken(currentUser.getId(), request.token());
        revokeDeviceByToken(request.token());
    }

    private void revokeDeviceByToken(String token) {
        userDeviceRepository.deleteByToken(token);
    }
}
