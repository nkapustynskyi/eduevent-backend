package pl.lodz.p.io.backend.notification.service.impl;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Service;
import pl.lodz.p.io.backend.notification.request.firebase_notification.DeliverToMultipleUsersRequest;
import pl.lodz.p.io.backend.notification.request.firebase_notification.DeliverToSingleUserRequest;
import pl.lodz.p.io.backend.notification.request.firebase_notification.RegisterDeviceRequest;
import pl.lodz.p.io.backend.notification.request.firebase_notification.RevokeDeviceRequest;
import pl.lodz.p.io.backend.notification.service.PushNotificationService;

//@Service
//@ConditionalOnMissingBean(PushNotificationService.class)
public class MockPushNotificationService implements PushNotificationService {

    @Override
    public void deliverToSingleUser(DeliverToSingleUserRequest request) {

    }

    @Override
    public void deliverToMultipleUsers(DeliverToMultipleUsersRequest request) {

    }

    @Override
    public void registerDevice(RegisterDeviceRequest request) {

    }

    @Override
    public void revokeDevice(RevokeDeviceRequest request) {

    }
}
