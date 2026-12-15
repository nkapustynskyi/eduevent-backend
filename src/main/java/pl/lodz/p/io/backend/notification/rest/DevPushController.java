package pl.lodz.p.io.backend.notification.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.firebase.messaging.*;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.lodz.p.io.backend.notification.entity.UserDeviceEntity;
import pl.lodz.p.io.backend.notification.exception.UnableToSendNotificationException;
import pl.lodz.p.io.backend.notification.request.firebase_notification.DeliverToSingleUserRequest;
import pl.lodz.p.io.backend.notification.service.PushNotificationService;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;


@RestController
@RequestMapping("/api/v1/push/_dev")
@ConditionalOnProperty(
        prefix = "pl.lodz.p.io.backend.features.dev-mode",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = false
)
@AllArgsConstructor
@Slf4j
public class DevPushController {
    @Autowired
    private final FirebaseMessaging firebaseMessaging;
    @Autowired
    private final ObjectMapper objectMapper;

    @GetMapping
    public ResponseEntity<?> health() {
        return ResponseEntity.ok().build();
    }

    @PostMapping("{deviceToken}")
    public ResponseEntity<?> sendPushToDevice(@RequestBody DeliverToSingleUserRequest request, @PathVariable String deviceToken) throws FirebaseMessagingException {
        firebaseMessaging.send(Message.builder().setToken(deviceToken).setNotification(Notification.builder().setTitle("Test").setBody("Hello").build()).build());
        return ResponseEntity.ok().build();

//        Message.Builder messageBuilder = Message.builder()
//                .setNotification(Notification.builder()
//                        .setTitle(request.title())
//                        .setBody(request.content())
//                        .build()
//                )
//                .setWebpushConfig(WebpushConfig.builder()
//                        .setNotification(WebpushNotification.builder()
//                                .setTitle(request.title())
//                                .setBody(request.content())
//                                .build())
//                        .putHeader("Urgency", "high")
//                        .build()
//                );
//
//
//        if (request.clickUrl() != null && !request.clickUrl().isBlank()) {
//            messageBuilder.putData("click_action", request.clickUrl());
//        }
//
//        if (request.payload() != null) {
//            Map<String, String> payloadData = new HashMap<>();
//            payloadData.put("payload_type", request.payload().getType());
//            try {
//                payloadData.put("payload", objectMapper.writeValueAsString(request.payload()));
//            } catch (Exception e) {
//                throw new UnableToSendNotificationException(e);
//            }
//            messageBuilder.putAllData(payloadData);
//        }
//
//        messageBuilder.setToken(deviceToken);
//        try {
//            String messageId = firebaseMessaging.send(messageBuilder.build());
//            return ResponseEntity.ok(Map.of("messageId", messageId));
//        } catch (FirebaseMessagingException e) {
//            var httpResponse = e.getHttpResponse();
//            int statusCode = httpResponse != null ? httpResponse.getStatusCode() : -1;
//            log.error(
//                    "FCM send failed. messagingErrorCode={}, httpStatus={}, message={}",
//                    e.getMessagingErrorCode(),
//                    statusCode,
//                    e.getMessage(),
//                    e
//            );
//            throw e;
//        }
    }
}
