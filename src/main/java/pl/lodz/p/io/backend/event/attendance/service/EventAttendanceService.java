package pl.lodz.p.io.backend.event.attendance.service;

import java.util.List;
import java.util.UUID;

import pl.lodz.p.io.backend.event.attendance.entity.EventTermAttendanceCheckSessionEntity;
import pl.lodz.p.io.backend.event.attendance.entity.TicketCheckEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermEntity;
import pl.lodz.p.io.backend.event.ticket.entity.TicketEntity;

public interface EventAttendanceService {
    List<EventTermAttendanceCheckSessionEntity> getSessions();

    EventTermAttendanceCheckSessionEntity getSession(UUID id);

    EventTermAttendanceCheckSessionEntity startSession(EventTermEntity eventTerm);

    TicketCheckEntity checkTicket(TicketEntity ticket, EventTermAttendanceCheckSessionEntity session);

    TicketCheckEntity checkTicket(String jwt, EventTermAttendanceCheckSessionEntity session);

    void stopSession(EventTermAttendanceCheckSessionEntity session);
}
