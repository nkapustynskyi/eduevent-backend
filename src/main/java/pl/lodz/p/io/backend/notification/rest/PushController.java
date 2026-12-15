package pl.lodz.p.io.backend.notification.rest;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.lodz.p.io.backend.notification.request.firebase_notification.RegisterDeviceRequest;
import pl.lodz.p.io.backend.notification.request.firebase_notification.RevokeDeviceRequest;
import pl.lodz.p.io.backend.notification.service.PushNotificationService;

@RestController
@RequestMapping("/api/v1/push")
public class PushController {

    private final PushNotificationService pushNotificationService;

    public PushController(PushNotificationService pushNotificationService) {
        this.pushNotificationService = pushNotificationService;
    }


    @PostMapping
    public ResponseEntity<?> registerDevice(RegisterDeviceRequest request) {
        pushNotificationService.registerDevice(request);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping
    public ResponseEntity<?> deleteDevice(RevokeDeviceRequest request) {
        pushNotificationService.revokeDevice(request);
        return ResponseEntity.noContent().build();
    }
}
