package pl.lodz.p.io.backend.event.management.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.lodz.p.io.backend.event.management.dto.request.*;
import pl.lodz.p.io.backend.event.management.dto.response.EventTermResponse;
import pl.lodz.p.io.backend.event.management.dto.response.TicketTypeResponse;
import pl.lodz.p.io.backend.event.management.entity.EventTermEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermTicketTypeEntity;
import pl.lodz.p.io.backend.event.management.mapper.EventManagementMapper;
import pl.lodz.p.io.backend.event.management.service.EventManager;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Tag(name = "Event Terms & Pricing", description = "Zarządzanie terminami wydarzeń oraz cennikiem biletów")
public class EventTermController {

    private final EventManager eventManager;
    private final EventManagementMapper mapper;

    @PostMapping("/api/v1/event/{eventId}/terms")
    @Operation(summary = "Dodaj nowy termin do wydarzenia")
    public ResponseEntity<EventTermResponse> addEventTerm(
            @PathVariable UUID eventId,
            @Valid @RequestBody CreateEventTermRequest request
    ) {
        EventTermEntity created = eventManager.addEventTerm(eventId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toEventTermResponse(created));
    }

    @GetMapping("/api/v1/event-term/{termId}")
    @Operation(summary = "Pobierz szczegóły terminu wydarzenia wraz z cennikiem")
    public ResponseEntity<EventTermResponse> getEventTermDetails(@PathVariable UUID termId) {
        EventTermEntity term = eventManager.getEventTermDetails(termId);
        return ResponseEntity.ok(mapper.toEventTermResponse(term));
    }

    @PatchMapping("/api/v1/event-term/{termId}")
    @Operation(summary = "Częściowo edytuj termin wydarzenia (aktualizowane są wyłącznie przekazane pola)")
    public ResponseEntity<EventTermResponse> updateEventTerm(
            @PathVariable UUID termId,
            @Valid @RequestBody UpdateEventTermRequest request
    ) {
        EventTermEntity updated = eventManager.updateEventTerm(termId, request);
        return ResponseEntity.ok(mapper.toEventTermResponse(updated));
    }

    @DeleteMapping("/api/v1/event-term/{termId}")
    @Operation(summary = "Usuń termin wydarzenia")
    public ResponseEntity<Void> deleteEventTerm(@PathVariable UUID termId) {
        eventManager.deleteEventTerm(termId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/v1/event-term/{termId}/ticket-types")
    @Operation(summary = "Dodaj typ biletu do terminu")
    public ResponseEntity<TicketTypeResponse> addTicketType(
            @PathVariable UUID termId,
            @Valid @RequestBody CreateTicketTypeRequest request
    ) {
        EventTermTicketTypeEntity created = eventManager.addTicketType(termId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toTicketTypeResponse(created));
    }

    @PatchMapping("/api/v1/event-term/ticket-types/{ticketTypeId}")
    @Operation(summary = "Częściowo edytuj nazwę lub cenę typu biletu (jeśli nie wystawiono jeszcze biletów)")
    public ResponseEntity<TicketTypeResponse> updateTicketType(
            @PathVariable UUID ticketTypeId,
            @Valid @RequestBody UpdateTicketTypeRequest request
    ) {
        EventTermTicketTypeEntity updated = eventManager.updateTicketType(ticketTypeId, request);
        return ResponseEntity.ok(mapper.toTicketTypeResponse(updated));
    }

    @PatchMapping("/api/v1/event-term/ticket-types/{ticketTypeId}/disable")
    @Operation(summary = "Wycofaj typ biletu ze sprzedaży (available = false)")
    public ResponseEntity<TicketTypeResponse> disableTicketType(@PathVariable UUID ticketTypeId) {
        EventTermTicketTypeEntity disabled = eventManager.disableTicketType(ticketTypeId);
        return ResponseEntity.ok(mapper.toTicketTypeResponse(disabled));
    }

    @DeleteMapping("/api/v1/event-term/ticket-types/{ticketTypeId}")
    @Operation(summary = "Trwale usuń typ biletu (jeśli nie wystawiono jeszcze biletów)")
    public ResponseEntity<Void> deleteTicketType(@PathVariable UUID ticketTypeId) {
        eventManager.deleteTicketType(ticketTypeId);
        return ResponseEntity.noContent().build();
    }
}
