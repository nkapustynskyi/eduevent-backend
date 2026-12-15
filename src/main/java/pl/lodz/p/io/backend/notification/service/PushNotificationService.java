package pl.lodz.p.io.backend.notification.service;

import jakarta.validation.Valid;
import pl.lodz.p.io.backend.notification.request.firebase_notification.*;

public interface PushNotificationService {

    void deliverToSingleUser(@Valid DeliverToSingleUserRequest request);


    void deliverToMultipleUsers(@Valid DeliverToMultipleUsersRequest request);


    void registerDevice(@Valid RegisterDeviceRequest request);

    void revokeDevice(@Valid RevokeDeviceRequest request);
}
