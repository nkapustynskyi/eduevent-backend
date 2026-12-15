package pl.lodz.p.io.backend.notification.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import pl.lodz.p.io.backend.common.NotFoundException;
import pl.lodz.p.io.backend.common.NotImplementedException;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.identity_provider.service.AuthenticationProvider;
import pl.lodz.p.io.backend.identity_provider.service.CurrentUserProvider;
import pl.lodz.p.io.backend.identity_provider.service.UserService;
import pl.lodz.p.io.backend.notification.entity.InAppNotificationEntity;
import pl.lodz.p.io.backend.notification.entity.UserNotificationEntity;
import pl.lodz.p.io.backend.notification.exception.NotificationNotFoundException;
import pl.lodz.p.io.backend.notification.exception.RecipientDoesntExistException;
import pl.lodz.p.io.backend.notification.exception.UserNotificationNotFoundException;
import pl.lodz.p.io.backend.notification.model.NotificationStatus;
import pl.lodz.p.io.backend.notification.repository.InAppNotificationEntityRepository;
import pl.lodz.p.io.backend.notification.repository.UserNotificationRepository;
import pl.lodz.p.io.backend.notification.request.notification.*;
import pl.lodz.p.io.backend.notification.service.SystemNotificationService;

import java.util.*;

@Slf4j
@Service
@Validated
@Transactional(propagation = Propagation.REQUIRED)
public class SystemNotificationServiceImpl implements SystemNotificationService {

    private final InAppNotificationEntityRepository inAppNotificationEntityRepository;
    private final UserNotificationRepository userNotificationRepository;
    private final UserService userService;
    private final CurrentUserProvider currentUserProvider;

    public SystemNotificationServiceImpl(
            InAppNotificationEntityRepository inAppNotificationEntityRepository,
            UserNotificationRepository userNotificationRepository,
            UserService userService,
            CurrentUserProvider currentUserProvider) {
        this.inAppNotificationEntityRepository = inAppNotificationEntityRepository;
        this.userNotificationRepository = userNotificationRepository;
        this.userService = userService;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    public List<UserNotificationEntity> getAllUserNotifications(GetUserNotificationsRequest request) {
        return userNotificationRepository.findAllByUserId(request.userId());
    }

    @Override
    public List<UserNotificationEntity> getUnreadUserNotifications(GetUnreadUserNotificationsRequest request) {
        return userNotificationRepository.findByUserIdAndStatus(request.userId(), NotificationStatus.SENT);
    }

    @Override
    public void sendNotificationToSingleUser(SendNotificationToSingleUserRequest request) {
        UserEntity recipient;
        try {
            recipient = userService.getById(request.userId());
        } catch (NotFoundException e) {
            throw new RecipientDoesntExistException(e);
        }

        InAppNotificationEntity notification = inAppNotificationEntityRepository.save(
                InAppNotificationEntity.builder()
                    .title(request.title().trim())
                    .content(request.content().trim())
                    .build()
        );

        userNotificationRepository.save(UserNotificationEntity.builder()
                .user(recipient)
                .notification(notification)
                .status(NotificationStatus.SENT)
                .build()
        );
    }

    @Override
    public void sendNotificationToMultipleUsers(SendNotificationToMultipleUsersRequest request) {
        InAppNotificationEntity notification = InAppNotificationEntity.builder()
                .title(request.title().trim())
                .content(request.content().trim())
                .build();

        List<UUID> notExistingUsers = new ArrayList<>();
        request.usersIds().parallelStream().forEach(userId -> {
            try {
                UserEntity recipient = userService.getById(userId);
                userNotificationRepository.save(UserNotificationEntity.builder()
                        .user(recipient)
                        .notification(notification)
                        .status(NotificationStatus.SENT)
                        .build()
                );
            } catch (NotFoundException e) {
                notExistingUsers.add(userId);
            }
        });

        log.warn("Notification returned to sender - users do not exist:\n{}", notExistingUsers.toArray());
    }

    @Override
    public void markNotificationAsRead(MarkNotificationAsReadRequest request) {
        UserEntity user = currentUserProvider.getCurrentUser().orElseThrow();
        UserNotificationEntity une = getNotificationByUserIdAndNotificationId(new GetUserNotificationByUserIdAndNotificationIdRequest(
                user.getId(), request.notificationId())
        );
        une.setStatus(NotificationStatus.READ);
        userNotificationRepository.save(une);
    }

    @Override
    public UserNotificationEntity getNotificationByUserIdAndNotificationId(GetUserNotificationByUserIdAndNotificationIdRequest request) {
        Optional<UserNotificationEntity> uneOpt = userNotificationRepository.findByUserIdAndNotificationId(request.userId(), request.notificationId());
        return uneOpt.orElseThrow(() -> new UserNotificationNotFoundException(request.userId(), request.notificationId()));
    }

    @Override
    public InAppNotificationEntity getNotificationById(GetNotificationByIdRequest request) {
        return inAppNotificationEntityRepository.findById(request.notificationId()).orElseThrow(
                () -> new NotificationNotFoundException(request.notificationId())
        );
    }
}
