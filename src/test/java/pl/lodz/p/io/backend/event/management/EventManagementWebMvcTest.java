package pl.lodz.p.io.backend.event.management;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import pl.lodz.p.io.backend.common.ForbiddenException;
import pl.lodz.p.io.backend.common.GlobalExceptionHandler;
import pl.lodz.p.io.backend.common.UnauthorizedException;
import pl.lodz.p.io.backend.event.management.configuration.EventManagementConfiguration;
import pl.lodz.p.io.backend.event.management.dto.request.ChangeEventStateRequest;
import pl.lodz.p.io.backend.event.management.dto.request.CreateEventRequest;
import pl.lodz.p.io.backend.event.management.dto.request.CreateEventTermRequest;
import pl.lodz.p.io.backend.event.management.dto.request.CreateTicketTypeRequest;
import pl.lodz.p.io.backend.event.management.dto.request.UpdateEventRequest;
import pl.lodz.p.io.backend.event.management.dto.request.UpdateEventTermRequest;
import pl.lodz.p.io.backend.event.management.dto.request.UpdateTicketTypeRequest;
import pl.lodz.p.io.backend.event.management.entity.EventEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermTicketTypeEntity;
import pl.lodz.p.io.backend.event.management.entity.TagEntity;
import pl.lodz.p.io.backend.event.management.entity.UserRoleInEventEntity;
import pl.lodz.p.io.backend.event.management.exception.EventNotFoundException;
import pl.lodz.p.io.backend.event.management.exception.InvalidEventDataException;
import pl.lodz.p.io.backend.event.management.exception.TicketTypeInUseException;
import pl.lodz.p.io.backend.event.management.mapper.EventManagementMapper;
import pl.lodz.p.io.backend.event.management.model.EventStatus;
import pl.lodz.p.io.backend.event.management.model.RoleInEvent;
import pl.lodz.p.io.backend.event.management.rest.EventController;
import pl.lodz.p.io.backend.event.management.rest.EventTagController;
import pl.lodz.p.io.backend.event.management.rest.EventTermController;
import pl.lodz.p.io.backend.event.management.rest.ManagementExceptionHandler;
import pl.lodz.p.io.backend.event.management.service.EventManager;
import pl.lodz.p.io.backend.event.management.service.EventManagerFacade;
import pl.lodz.p.io.backend.event.management.service.EventTagService;
import pl.lodz.p.io.backend.event.management.service.impl.EventManagerFacadeImpl;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.identity_provider.model.UserRole;
import pl.lodz.p.io.backend.identity_provider.rest.SecurityConfig;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {EventController.class, EventTermController.class, EventTagController.class})
@Import({
        EventManagementConfiguration.class,
        EventManagementMapper.class,
        ManagementExceptionHandler.class,
        GlobalExceptionHandler.class,
        SecurityConfig.class
})
class EventManagementWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RequestMappingHandlerMapping handlerMapping;

    @MockitoBean
    private EventManager eventManager;

    @MockitoBean
    private EventTagService eventTagService;

    @Test
    void postEventReturns201WithMappedDetails() throws Exception {
        UUID eventId = UUID.randomUUID();
        UserEntity organizer = sampleUser();
        EventEntity event = sampleEvent(eventId, EventStatus.DRAFT, organizer);
        when(eventManager.createEvent(any(CreateEventRequest.class))).thenReturn(event);

        mockMvc.perform(post("/api/v1/event")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Konferencja",
                                  "description": "Opis"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(eventId.toString()))
                .andExpect(jsonPath("$.name").value("Konferencja"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.organizer.userId").value(organizer.getId().toString()))
                .andExpect(jsonPath("$.helpers[0].userId").value(organizer.getId().toString()))
                .andExpect(jsonPath("$.terms").isEmpty());
    }

    @Test
    void getEventDetailsReturns200WithMappedDetails() throws Exception {
        UUID eventId = UUID.randomUUID();
        EventEntity event = sampleEvent(eventId, EventStatus.PUBLISHED, sampleUser());
        when(eventManager.getEventDetails(eventId)).thenReturn(event);

        mockMvc.perform(get("/api/v1/event/{eventId}", eventId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(eventId.toString()))
                .andExpect(jsonPath("$.status").value("PUBLISHED"));
    }

    @Test
    void getMyEventsDefaultsIncludeArchivedToFalse() throws Exception {
        UUID eventId = UUID.randomUUID();
        EventEntity event = sampleEvent(eventId, EventStatus.DRAFT, sampleUser());
        when(eventManager.getOrganizerEvents(false)).thenReturn(List.of(event));

        mockMvc.perform(get("/api/v1/event/my"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(eventId.toString()))
                .andExpect(jsonPath("$[0].termsCount").value(0));

        verify(eventManager).getOrganizerEvents(false);
    }

    @Test
    void getMyEventsForwardsIncludeArchivedTrue() throws Exception {
        when(eventManager.getOrganizerEvents(true)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/event/my").param("includeArchived", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        verify(eventManager).getOrganizerEvents(true);
    }

    @Test
    void patchEventReturns200WithUpdatedEvent() throws Exception {
        UUID eventId = UUID.randomUUID();
        EventEntity updated = sampleEvent(eventId, EventStatus.DRAFT, sampleUser());
        updated.setName("Nowa nazwa");
        when(eventManager.updateEvent(eq(eventId), eq(new UpdateEventRequest("Nowa nazwa", null)))).thenReturn(updated);

        mockMvc.perform(patch("/api/v1/event/{eventId}", eventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Nowa nazwa"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nowa nazwa"));
    }

    @Test
    void deleteEventReturns204() throws Exception {
        UUID eventId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/event/{eventId}", eventId))
                .andExpect(status().isNoContent());

        verify(eventManager).deleteEvent(eventId);
    }

    @Test
    void patchEventStatusReturns200WithNewStatus() throws Exception {
        UUID eventId = UUID.randomUUID();
        EventEntity published = sampleEvent(eventId, EventStatus.PUBLISHED, sampleUser());
        when(eventManager.changeEventState(eq(eventId), eq(new ChangeEventStateRequest(EventStatus.PUBLISHED))))
                .thenReturn(published);

        mockMvc.perform(patch("/api/v1/event/{eventId}/status", eventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "PUBLISHED"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));
    }

    @Test
    void putEventTagsReturns200WithAssignedTags() throws Exception {
        UUID eventId = UUID.randomUUID();
        UUID tagId = UUID.randomUUID();
        TagEntity tag = TagEntity.builder().id(tagId).name("Java").build();
        when(eventTagService.assignTagsToEvent(eventId, Set.of(tagId), Set.of("AI"))).thenReturn(List.of(tag));

        mockMvc.perform(put("/api/v1/event/{eventId}/tags", eventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tagIds": ["%s"],
                                  "newTagNames": ["AI"]
                                }
                                """.formatted(tagId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(tagId.toString()))
                .andExpect(jsonPath("$[0].name").value("Java"));
    }

    @Test
    void getEventHelpersReturns200WithHelperList() throws Exception {
        UUID eventId = UUID.randomUUID();
        UserEntity helper = sampleUser();
        UserRoleInEventEntity role = UserRoleInEventEntity.builder()
                .id(UUID.randomUUID())
                .user(helper)
                .role(RoleInEvent.EMPLOYEE)
                .createdAt(Instant.parse("2026-06-01T10:00:00Z"))
                .build();
        when(eventManager.getHelpers(eventId)).thenReturn(List.of(role));

        mockMvc.perform(get("/api/v1/event/{eventId}/helpers", eventId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(helper.getId().toString()))
                .andExpect(jsonPath("$[0].role").value("EMPLOYEE"));
    }

    @Test
    void postEventHelperReturns201WithAddedHelper() throws Exception {
        UUID eventId = UUID.randomUUID();
        UserEntity helper = sampleUser();
        UserRoleInEventEntity role = UserRoleInEventEntity.builder()
                .id(UUID.randomUUID())
                .user(helper)
                .role(RoleInEvent.EMPLOYEE)
                .build();
        when(eventManager.addHelper(eventId, helper.getId())).thenReturn(role);

        mockMvc.perform(post("/api/v1/event/{eventId}/helpers", eventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "%s"
                                }
                                """.formatted(helper.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(helper.getId().toString()))
                .andExpect(jsonPath("$.role").value("EMPLOYEE"));
    }

    @Test
    void deleteEventHelperReturns204() throws Exception {
        UUID eventId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/event/{eventId}/helpers/{userId}", eventId, userId))
                .andExpect(status().isNoContent());

        verify(eventManager).removeHelper(eventId, userId);
    }

    @Test
    void postEventTermReturns201WithMappedTerm() throws Exception {
        UUID eventId = UUID.randomUUID();
        UUID termId = UUID.randomUUID();
        EventEntity event = EventEntity.builder().id(eventId).name("Konferencja").status(EventStatus.DRAFT).build();
        EventTermEntity term = sampleTerm(termId, event);
        when(eventManager.addEventTerm(eq(eventId), any(CreateEventTermRequest.class))).thenReturn(term);

        mockMvc.perform(post("/api/v1/event/{eventId}/terms", eventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Dzień 1",
                                  "location": "Aula A1",
                                  "start": "2026-07-01T10:00:00",
                                  "end": "2026-07-01T14:00:00",
                                  "seatLimit": 100
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(termId.toString()))
                .andExpect(jsonPath("$.eventId").value(eventId.toString()))
                .andExpect(jsonPath("$.name").value("Dzień 1"))
                .andExpect(jsonPath("$.seatLimit").value(100));
    }

    @Test
    void getEventTermDetailsReturns200() throws Exception {
        UUID eventId = UUID.randomUUID();
        UUID termId = UUID.randomUUID();
        EventEntity event = EventEntity.builder().id(eventId).name("Konferencja").status(EventStatus.PUBLISHED).build();
        EventTermEntity term = sampleTerm(termId, event);
        when(eventManager.getEventTermDetails(termId)).thenReturn(term);

        mockMvc.perform(get("/api/v1/event-term/{termId}", termId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(termId.toString()))
                .andExpect(jsonPath("$.location").value("Aula A1"));
    }

    @Test
    void patchEventTermReturns200() throws Exception {
        UUID eventId = UUID.randomUUID();
        UUID termId = UUID.randomUUID();
        EventEntity event = EventEntity.builder().id(eventId).name("Konferencja").status(EventStatus.DRAFT).build();
        EventTermEntity term = sampleTerm(termId, event);
        term.setSeatLimit(150);
        when(eventManager.updateEventTerm(eq(termId), any(UpdateEventTermRequest.class))).thenReturn(term);

        mockMvc.perform(patch("/api/v1/event-term/{termId}", termId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "seatLimit": 150
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seatLimit").value(150));
    }

    @Test
    void deleteEventTermReturns204() throws Exception {
        UUID termId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/event-term/{termId}", termId))
                .andExpect(status().isNoContent());

        verify(eventManager).deleteEventTerm(termId);
    }

    @Test
    void postTicketTypeReturns201() throws Exception {
        UUID termId = UUID.randomUUID();
        UUID ticketTypeId = UUID.randomUUID();
        EventTermEntity term = EventTermEntity.builder().id(termId).build();
        EventTermTicketTypeEntity ticketType = EventTermTicketTypeEntity.builder()
                .id(ticketTypeId).eventTerm(term).name("VIP").price(99.5f).available(true).build();
        when(eventManager.addTicketType(eq(termId), eq(new CreateTicketTypeRequest("VIP", 99.5f)))).thenReturn(ticketType);

        mockMvc.perform(post("/api/v1/event-term/{termId}/ticket-types", termId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "VIP",
                                  "price": 99.5
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(ticketTypeId.toString()))
                .andExpect(jsonPath("$.eventTermId").value(termId.toString()))
                .andExpect(jsonPath("$.price").value(99.5))
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void patchTicketTypeReturns200() throws Exception {
        UUID termId = UUID.randomUUID();
        UUID ticketTypeId = UUID.randomUUID();
        EventTermEntity term = EventTermEntity.builder().id(termId).build();
        EventTermTicketTypeEntity ticketType = EventTermTicketTypeEntity.builder()
                .id(ticketTypeId).eventTerm(term).name("Normalny").price(60f).available(true).build();
        when(eventManager.updateTicketType(eq(ticketTypeId), eq(new UpdateTicketTypeRequest(null, 60f))))
                .thenReturn(ticketType);

        mockMvc.perform(patch("/api/v1/event-term/ticket-types/{ticketTypeId}", ticketTypeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "price": 60
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(60.0));
    }

    @Test
    void patchDisableTicketTypeReturns200WithAvailableFalse() throws Exception {
        UUID termId = UUID.randomUUID();
        UUID ticketTypeId = UUID.randomUUID();
        EventTermEntity term = EventTermEntity.builder().id(termId).build();
        EventTermTicketTypeEntity disabled = EventTermTicketTypeEntity.builder()
                .id(ticketTypeId).eventTerm(term).name("Normalny").price(50f).available(false).build();
        when(eventManager.disableTicketType(ticketTypeId)).thenReturn(disabled);

        mockMvc.perform(patch("/api/v1/event-term/ticket-types/{ticketTypeId}/disable", ticketTypeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
    }

    @Test
    void deleteTicketTypeReturns204() throws Exception {
        UUID ticketTypeId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/event-term/ticket-types/{ticketTypeId}", ticketTypeId))
                .andExpect(status().isNoContent());

        verify(eventManager).deleteTicketType(ticketTypeId);
    }

    @Test
    void getTagsReturns200WithTagList() throws Exception {
        UUID tagId = UUID.randomUUID();
        when(eventTagService.getAllTags()).thenReturn(List.of(TagEntity.builder().id(tagId).name("AI").build()));

        mockMvc.perform(get("/api/v1/tag"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(tagId.toString()))
                .andExpect(jsonPath("$[0].name").value("AI"));
    }

    @Test
    void postTagReturns201WithCreatedTag() throws Exception {
        UUID tagId = UUID.randomUUID();
        when(eventTagService.createTag("Java")).thenReturn(TagEntity.builder().id(tagId).name("Java").build());

        mockMvc.perform(post("/api/v1/tag")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Java"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(tagId.toString()))
                .andExpect(jsonPath("$.name").value("Java"));
    }

    @Test
    void deleteTagReturns204() throws Exception {
        UUID tagId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/tag/{tagId}", tagId))
                .andExpect(status().isNoContent());

        verify(eventTagService).deleteTag(tagId);
    }

    @Test
    void postEventReturns400WithFieldErrorsWhenBeanValidationFails() throws Exception {
        mockMvc.perform(post("/api/v1/event")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.name").exists());

        verifyNoInteractions(eventManager);
    }

    @Test
    void patchEventReturns400WhenProvidedNameIsBlank() throws Exception {
        mockMvc.perform(patch("/api/v1/event/{eventId}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.name").exists());

        verifyNoInteractions(eventManager);
    }

    @Test
    void returns400WhenServiceThrowsInvalidEventDataException() throws Exception {
        UUID eventId = UUID.randomUUID();
        when(eventManager.addEventTerm(eq(eventId), any(CreateEventTermRequest.class)))
                .thenThrow(new InvalidEventDataException("Term end date must be after start date"));

        mockMvc.perform(post("/api/v1/event/{eventId}/terms", eventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Dzień 1",
                                  "location": "Aula",
                                  "start": "2026-07-01T14:00:00",
                                  "end": "2026-07-01T10:00:00",
                                  "seatLimit": 10
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Term end date must be after start date"));
    }

    @Test
    void returns400WhenRequestPayloadIsMalformedJson() throws Exception {
        mockMvc.perform(patch("/api/v1/event/{eventId}/status", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "UNKNOWN_STATUS"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(eventManager);
    }

    @Test
    void returns400WhenPathVariableIsNotValidUuid() throws Exception {
        mockMvc.perform(get("/api/v1/event/{eventId}", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(eventManager);
    }

    @Test
    void returns401WhenServiceThrowsUnauthorizedException() throws Exception {
        when(eventManager.getOrganizerEvents(false)).thenThrow(new UnauthorizedException("Authentication required"));

        mockMvc.perform(get("/api/v1/event/my"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    @Test
    void returns403WhenServiceThrowsForbiddenException() throws Exception {
        UUID eventId = UUID.randomUUID();
        when(eventManager.getHelpers(eventId)).thenThrow(new ForbiddenException("Access denied"));

        mockMvc.perform(get("/api/v1/event/{eventId}/helpers", eventId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

    @Test
    void returns404WhenServiceThrowsNotFoundException() throws Exception {
        UUID eventId = UUID.randomUUID();
        when(eventManager.getEventDetails(eventId)).thenThrow(new EventNotFoundException(eventId));

        mockMvc.perform(get("/api/v1/event/{eventId}", eventId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void returns409WhenServiceThrowsConflictException() throws Exception {
        UUID ticketTypeId = UUID.randomUUID();
        when(eventManager.updateTicketType(eq(ticketTypeId), any(UpdateTicketTypeRequest.class)))
                .thenThrow(new TicketTypeInUseException(ticketTypeId));

        mockMvc.perform(patch("/api/v1/event-term/ticket-types/{ticketTypeId}", ticketTypeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "price": 120
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void eventManagerFacadeIsNotExposedAsRestController() {
        assertThat(AnnotationUtils.findAnnotation(EventManagerFacade.class, RestController.class)).isNull();
        assertThat(AnnotationUtils.findAnnotation(EventManagerFacade.class, Controller.class)).isNull();
        assertThat(AnnotationUtils.findAnnotation(EventManagerFacade.class, RequestMapping.class)).isNull();
        assertThat(AnnotationUtils.findAnnotation(EventManagerFacadeImpl.class, RestController.class)).isNull();
        assertThat(AnnotationUtils.findAnnotation(EventManagerFacadeImpl.class, Controller.class)).isNull();
        assertThat(AnnotationUtils.findAnnotation(EventManagerFacadeImpl.class, RequestMapping.class)).isNull();

        assertThat(handlerMapping.getHandlerMethods().values())
                .noneMatch(handler -> EventManagerFacade.class.isAssignableFrom(handler.getBeanType()));
    }

    private UserEntity sampleUser() {
        return UserEntity.builder()
                .id(UUID.randomUUID())
                .firstName("Jan")
                .lastName("Kowalski")
                .email("jan@example.com")
                .photoUrl("https://example.com/avatar.png")
                .passwordHash("hash")
                .role(UserRole.UNIT)
                .enabled(true)
                .build();
    }

    private EventEntity sampleEvent(UUID eventId, EventStatus status, UserEntity organizer) {
        EventEntity event = EventEntity.builder()
                .id(eventId)
                .name("Konferencja")
                .description("Opis")
                .status(status)
                .build();
        event.getUserRoles().add(UserRoleInEventEntity.builder()
                .id(UUID.randomUUID()).event(event).user(organizer).role(RoleInEvent.ORGANIZER).build());
        event.getUserRoles().add(UserRoleInEventEntity.builder()
                .id(UUID.randomUUID()).event(event).user(organizer).role(RoleInEvent.EMPLOYEE).build());
        return event;
    }

    private EventTermEntity sampleTerm(UUID termId, EventEntity event) {
        return EventTermEntity.builder()
                .id(termId)
                .event(event)
                .name("Dzień 1")
                .location("Aula A1")
                .start(LocalDateTime.of(2026, 7, 1, 10, 0))
                .end(LocalDateTime.of(2026, 7, 1, 14, 0))
                .seatLimit(100)
                .build();
    }
}
