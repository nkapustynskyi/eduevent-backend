package pl.lodz.p.io.backend.event.attendance.rest;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pl.lodz.p.io.backend.common.NotImplementedException;
import pl.lodz.p.io.backend.event.attendance.dto.AttendenceCheckSessionDto;
import pl.lodz.p.io.backend.event.attendance.dto.CheckTicketByJwtRequest;
import pl.lodz.p.io.backend.event.attendance.dto.TicketCheckDto;

@RestController
@RequestMapping("/api/v1/attendance")
public class AttendanceController {
    @GetMapping("/")
    ResponseEntity<List<AttendenceCheckSessionDto>> getSessions() {
        throw new NotImplementedException();
    }

    @GetMapping("/{sessionId}")
    ResponseEntity<AttendenceCheckSessionDto> getSession(UUID sessionId) {
        throw new NotImplementedException();
    }

    @GetMapping("/term/{eventTermId}")
    ResponseEntity<List<AttendenceCheckSessionDto>> getSessionsForEventTerm(UUID eventTermId) {
        throw new NotImplementedException();
    }

    @PostMapping("/term/{eventTermId}")
    ResponseEntity<AttendenceCheckSessionDto> startSessionForEventTerm(UUID eventTermId) {
        throw new NotImplementedException();
    }

    @PostMapping("/{sessionId}/check/{ticketId}")
    ResponseEntity<TicketCheckDto> checkTicket(UUID ticketId, UUID sessionId) {
        throw new NotImplementedException();
    }

    @PostMapping("/{sessionId}/check/jwt")
    ResponseEntity<TicketCheckDto> checkTicketByJwt(@RequestBody CheckTicketByJwtRequest jwt, UUID sessionId) {
        throw new NotImplementedException();
    }

    @PostMapping("/{sessionId}/stop")
    void stopSession(UUID sessionId) {
        throw new NotImplementedException();
    }
}
