package pl.lodz.p.io.backend.event.ticket.rest;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import pl.lodz.p.io.backend.common.ApiErrorResponse;
import pl.lodz.p.io.backend.event.ticket.exception.NoEntriesLeftException;
import pl.lodz.p.io.backend.event.ticket.exception.TicketModifiedConcurrentlyException;
import pl.lodz.p.io.backend.event.ticket.exception.TicketNotUsableException;

@RestControllerAdvice(basePackages = "pl.lodz.p.io.backend.event.ticket.rest")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TicketExceptionHandler {

    @ExceptionHandler({
            NoEntriesLeftException.class,
            TicketNotUsableException.class,
            TicketModifiedConcurrentlyException.class
    })
    public ResponseEntity<ApiErrorResponse> handleConflict(RuntimeException exception) {
        return ApiErrorResponse.toResponseEntity(HttpStatus.CONFLICT, exception.getMessage());
    }

}
