package pl.lodz.p.io.backend.common;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(
        int status,
        String error,
        String message,
        Instant timestamp,
        Map<String, String> fieldErrors
) {

    public static ResponseEntity<ApiErrorResponse> toResponseEntity(HttpStatus status, String message) {
        return toResponseEntity(status, message, null);
    }

    public static ResponseEntity<ApiErrorResponse> toResponseEntity(
            HttpStatus status,
            String message,
            Map<String, String> fieldErrors
    ) {
        ApiErrorResponse body = new ApiErrorResponse(
                status.value(),
                status.getReasonPhrase(),
                message,
                Instant.now(),
                fieldErrors
        );
        return ResponseEntity.status(status).body(body);
    }
}
