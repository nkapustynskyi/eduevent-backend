package pl.lodz.p.io.backend.common;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiErrorResponse> handleUnauthorized(UnauthorizedException cause) {
        log.trace("Unauthorized exception occurred", cause);
        return ApiErrorResponse.toResponseEntity(HttpStatus.UNAUTHORIZED, cause.getMessage());
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiErrorResponse> handleForbidden(ForbiddenException cause) {
        log.trace("Forbidden exception occurred", cause);
        return ApiErrorResponse.toResponseEntity(HttpStatus.FORBIDDEN, cause.getMessage());
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiErrorResponse> notFoundExceptionHandler(NotFoundException cause) {
        log.trace("Not found exception occurred", cause);
        return ApiErrorResponse.toResponseEntity(HttpStatus.NOT_FOUND, cause.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException cause) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fieldError : cause.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return ApiErrorResponse.toResponseEntity(HttpStatus.BAD_REQUEST, "Validation failed.", fieldErrors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(ConstraintViolationException cause) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        cause.getConstraintViolations().forEach(violation ->
                fieldErrors.putIfAbsent(violation.getPropertyPath().toString(), violation.getMessage())
        );
        return ApiErrorResponse.toResponseEntity(HttpStatus.BAD_REQUEST, "Validation failed.", fieldErrors);
    }

    @ExceptionHandler(NotImplementedException.class)
    public ResponseEntity<ApiErrorResponse> handleNotImplemented(NotImplementedException cause) {
        return ApiErrorResponse.toResponseEntity(HttpStatus.NOT_IMPLEMENTED, cause.getMessage());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ApiErrorResponse> handleOptimisticLocking(OptimisticLockingFailureException cause) {
        return ApiErrorResponse.toResponseEntity(HttpStatus.CONFLICT, cause.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> exceptionHandler(Exception cause, WebRequest request) {
        String message = "Unhandled exception occurred.";
        log.error(message + "\nComing from request:\n{}", request, cause);
        return ApiErrorResponse.toResponseEntity(HttpStatus.INTERNAL_SERVER_ERROR, message);
    }
}
