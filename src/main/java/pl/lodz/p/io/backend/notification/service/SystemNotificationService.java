package pl.lodz.p.io.backend.notification.service;

import jakarta.validation.Valid;
import pl.lodz.p.io.backend.notification.entity.InAppNotificationEntity;
import pl.lodz.p.io.backend.notification.entity.UserNotificationEntity;
import pl.lodz.p.io.backend.notification.request.notification.*;

import java.util.List;

public interface SystemNotificationService {

    List<UserNotificationEntity> getAllUserNotifications(@Valid GetUserNotificationsRequest request);

    List<UserNotificationEntity> getUnreadUserNotifications(@Valid GetUnreadUserNotificationsRequest request);

    void sendNotificationToSingleUser(@Valid SendNotificationToSingleUserRequest request);

    void sendNotificationToMultipleUsers(@Valid SendNotificationToMultipleUsersRequest request);

    void markNotificationAsRead(@Valid MarkNotificationAsReadRequest request);

    UserNotificationEntity getNotificationByUserIdAndNotificationId(@Valid GetUserNotificationByUserIdAndNotificationIdRequest request);

    InAppNotificationEntity getNotificationById(@Valid GetNotificationByIdRequest request);
}
