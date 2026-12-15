package pl.lodz.p.io.backend.event.management.service;

import pl.lodz.p.io.backend.event.attendance.service.EventAttendanceService;
import pl.lodz.p.io.backend.event.registration.service.EventRegistrationService;
import pl.lodz.p.io.backend.event.schedule.service.EventTermScheduleService;
import pl.lodz.p.io.backend.event.ticket.service.EventTicketService;

public interface EventManagerFacade {

    EventManager eventManager();

    EventTagService eventTagService();

    EventRegistrationService registrationService();

    EventTermScheduleService scheduleService();

    EventAttendanceService attendanceService();

    EventTicketService ticketService();
}
