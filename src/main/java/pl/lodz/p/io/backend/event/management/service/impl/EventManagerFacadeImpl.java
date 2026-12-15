package pl.lodz.p.io.backend.event.management.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import pl.lodz.p.io.backend.event.attendance.service.EventAttendanceService;
import pl.lodz.p.io.backend.event.management.service.EventManager;
import pl.lodz.p.io.backend.event.management.service.EventManagerFacade;
import pl.lodz.p.io.backend.event.management.service.EventTagService;
import pl.lodz.p.io.backend.event.registration.service.EventRegistrationService;
import pl.lodz.p.io.backend.event.schedule.service.EventTermScheduleService;
import pl.lodz.p.io.backend.event.ticket.service.EventTicketService;

@Service
@RequiredArgsConstructor
public class EventManagerFacadeImpl implements EventManagerFacade {

    private final EventManager eventManager;
    private final EventTagService eventTagService;
    private final EventRegistrationService registrationService;
    private final EventTermScheduleService scheduleService;
    private final ObjectProvider<EventAttendanceService> attendanceServiceProvider;
    private final EventTicketService ticketService;

    @Override
    public EventManager eventManager() {
        return eventManager;
    }

    @Override
    public EventTagService eventTagService() {
        return eventTagService;
    }

    @Override
    public EventRegistrationService registrationService() {
        return registrationService;
    }

    @Override
    public EventTermScheduleService scheduleService() {
        return scheduleService;
    }

    @Override
    public EventAttendanceService attendanceService() {
        return attendanceServiceProvider.getIfAvailable();
    }

    @Override
    public EventTicketService ticketService() {
        return ticketService;
    }
}
