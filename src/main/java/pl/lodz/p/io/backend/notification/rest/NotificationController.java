package pl.lodz.p.io.backend.notification.rest;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.lodz.p.io.backend.notification.request.notification.GetNotificationByIdRequest;
import pl.lodz.p.io.backend.notification.service.SystemNotificationService;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notification")
public class NotificationController {

    private final SystemNotificationService systemNotificationService;

    public NotificationController(SystemNotificationService systemNotificationService) {
        this.systemNotificationService = systemNotificationService;
    }

    @GetMapping("{id}")
    public ResponseEntity<?> getNotificationById(@PathVariable UUID id) {
        return ResponseEntity.ok(systemNotificationService.getNotificationById(new GetNotificationByIdRequest(id)));
    }

}
