package pl.lodz.p.io.backend.event.management.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.lodz.p.io.backend.event.management.dto.request.*;
import pl.lodz.p.io.backend.event.management.dto.response.EventDetailsResponse;
import pl.lodz.p.io.backend.event.management.dto.response.EventSummaryResponse;
import pl.lodz.p.io.backend.event.management.dto.response.EventUserResponse;
import pl.lodz.p.io.backend.event.management.dto.response.TagResponse;
import pl.lodz.p.io.backend.event.management.entity.EventEntity;
import pl.lodz.p.io.backend.event.management.entity.TagEntity;
import pl.lodz.p.io.backend.event.management.entity.UserRoleInEventEntity;
import pl.lodz.p.io.backend.event.management.mapper.EventManagementMapper;
import pl.lodz.p.io.backend.event.management.service.EventManager;
import pl.lodz.p.io.backend.event.management.service.EventTagService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/event")
@RequiredArgsConstructor
@Tag(name = "Events", description = "Zarządzanie wydarzeniami, ich statusem, tagami oraz pomocnikami")
public class EventController {

    private final EventManager eventManager;
    private final EventTagService eventTagService;
    private final EventManagementMapper mapper;

    @PostMapping
    @Operation(summary = "Utwórz nowe wydarzenie w statusie DRAFT (terminy dodawane są osobno)")
    public ResponseEntity<EventDetailsResponse> createEvent(@Valid @RequestBody CreateEventRequest request) {
        EventEntity created = eventManager.createEvent(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toEventDetailsResponse(created));
    }

    @GetMapping("/{eventId}")
    @Operation(summary = "Pobierz szczegóły wydarzenia")
    public ResponseEntity<EventDetailsResponse> getEventDetails(@PathVariable UUID eventId) {
        EventEntity event = eventManager.getEventDetails(eventId);
        return ResponseEntity.ok(mapper.toEventDetailsResponse(event));
    }

    @GetMapping("/my")
    @Operation(summary = "Pobierz listę wydarzeń bieżącego organizatora")
    public ResponseEntity<List<EventSummaryResponse>> getMyEvents(
            @RequestParam(defaultValue = "false") boolean includeArchived
    ) {
        List<EventEntity> events = eventManager.getOrganizerEvents(includeArchived);
        return ResponseEntity.ok(mapper.toEventSummaryResponses(events));
    }

    @PatchMapping("/{eventId}")
    @Operation(summary = "Częściowo edytuj dane wydarzenia (aktualizowane są wyłącznie przekazane pola)")
    public ResponseEntity<EventDetailsResponse> updateEvent(
            @PathVariable UUID eventId,
            @Valid @RequestBody UpdateEventRequest request
    ) {
        EventEntity updated = eventManager.updateEvent(eventId, request);
        return ResponseEntity.ok(mapper.toEventDetailsResponse(updated));
    }

    @DeleteMapping("/{eventId}")
    @Operation(summary = "Trwale usuń wydarzenie")
    public ResponseEntity<Void> deleteEvent(@PathVariable UUID eventId) {
        eventManager.deleteEvent(eventId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{eventId}/status")
    @Operation(summary = "Zmień status wydarzenia (DRAFT, PUBLISHED, CANCELLED, ARCHIVED)")
    public ResponseEntity<EventDetailsResponse> changeEventState(
            @PathVariable UUID eventId,
            @Valid @RequestBody ChangeEventStateRequest request
    ) {
        EventEntity updated = eventManager.changeEventState(eventId, request);
        return ResponseEntity.ok(mapper.toEventDetailsResponse(updated));
    }

    @PutMapping("/{eventId}/tags")
    @Operation(summary = "Przypisz tagi do wydarzenia")
    public ResponseEntity<List<TagResponse>> assignTags(
            @PathVariable UUID eventId,
            @Valid @RequestBody AssignTagsRequest request
    ) {
        List<TagEntity> tags = eventTagService.assignTagsToEvent(eventId, request.tagIds(), request.newTagNames());
        return ResponseEntity.ok(mapper.toTagResponses(tags));
    }

    @GetMapping("/{eventId}/helpers")
    @Operation(summary = "Pobierz listę pomocników przypisanych do wydarzenia")
    public ResponseEntity<List<EventUserResponse>> getHelpers(@PathVariable UUID eventId) {
        List<UserRoleInEventEntity> helpers = eventManager.getHelpers(eventId);
        return ResponseEntity.ok(mapper.toEventUserResponses(helpers));
    }

    @PostMapping("/{eventId}/helpers")
    @Operation(summary = "Dodaj pomocnika (EMPLOYEE) do wydarzenia")
    public ResponseEntity<EventUserResponse> addHelper(
            @PathVariable UUID eventId,
            @Valid @RequestBody AddHelperRequest request
    ) {
        UserRoleInEventEntity helper = eventManager.addHelper(eventId, request.userId());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toEventUserResponse(helper));
    }

    @DeleteMapping("/{eventId}/helpers/{userId}")
    @Operation(summary = "Usuń pomocnika (EMPLOYEE) z wydarzenia")
    public ResponseEntity<Void> removeHelper(
            @PathVariable UUID eventId,
            @PathVariable UUID userId
    ) {
        eventManager.removeHelper(eventId, userId);
        return ResponseEntity.noContent().build();
    }
}
