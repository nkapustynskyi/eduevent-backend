package pl.lodz.p.io.backend.event.management.rest;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import pl.lodz.p.io.backend.common.ApiErrorResponse;
import pl.lodz.p.io.backend.event.management.exception.EventManagementConflictException;
import pl.lodz.p.io.backend.event.management.exception.InvalidEventDataException;

@RestControllerAdvice(basePackages = "pl.lodz.p.io.backend.event.management.rest")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ManagementExceptionHandler {

    @ExceptionHandler(EventManagementConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleConflict(EventManagementConflictException ex) {
        return ApiErrorResponse.toResponseEntity(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InvalidEventDataException.class)
    public ResponseEntity<ApiErrorResponse> handleBadRequest(InvalidEventDataException ex) {
        return ApiErrorResponse.toResponseEntity(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableMessage(HttpMessageNotReadableException ex) {
        return ApiErrorResponse.toResponseEntity(HttpStatus.BAD_REQUEST, "Malformed request payload.");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return ApiErrorResponse.toResponseEntity(HttpStatus.BAD_REQUEST, "Invalid value for parameter '" + ex.getName() + "'.");
    }
}
