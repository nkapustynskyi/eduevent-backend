package pl.lodz.p.io.backend.event.management.service;

import pl.lodz.p.io.backend.event.management.dto.request.*;
import pl.lodz.p.io.backend.event.management.entity.EventEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermTicketTypeEntity;
import pl.lodz.p.io.backend.event.management.entity.UserRoleInEventEntity;

import java.util.List;
import java.util.UUID;

public interface EventManager {

    EventEntity createEvent(CreateEventRequest request);

    EventEntity updateEvent(UUID eventId, UpdateEventRequest request);

    void deleteEvent(UUID eventId);

    EventEntity getEventDetails(UUID eventId);

    List<EventEntity> getOrganizerEvents(boolean includeArchived);

    EventEntity changeEventState(UUID eventId, ChangeEventStateRequest request);

    EventTermEntity addEventTerm(UUID eventId, CreateEventTermRequest request);

    EventTermEntity updateEventTerm(UUID termId, UpdateEventTermRequest request);

    void deleteEventTerm(UUID termId);

    EventTermEntity getEventTermDetails(UUID termId);

    EventTermTicketTypeEntity addTicketType(UUID termId, CreateTicketTypeRequest request);

    EventTermTicketTypeEntity updateTicketType(UUID ticketTypeId, UpdateTicketTypeRequest request);

    EventTermTicketTypeEntity disableTicketType(UUID ticketTypeId);

    void deleteTicketType(UUID ticketTypeId);

    UserRoleInEventEntity addHelper(UUID eventId, UUID userId);

    void removeHelper(UUID eventId, UUID userId);

    List<UserRoleInEventEntity> getHelpers(UUID eventId);
}
