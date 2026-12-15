package pl.lodz.p.io.backend.event.management.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.lodz.p.io.backend.event.management.dto.request.CreateTagRequest;
import pl.lodz.p.io.backend.event.management.dto.response.TagResponse;
import pl.lodz.p.io.backend.event.management.entity.TagEntity;
import pl.lodz.p.io.backend.event.management.mapper.EventManagementMapper;
import pl.lodz.p.io.backend.event.management.service.EventTagService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tag")
@RequiredArgsConstructor
@Tag(name = "Event Tags", description = "Zarządzanie globalnym słownikiem tagów (kategorii wydarzeń)")
public class EventTagController {

    private final EventTagService eventTagService;
    private final EventManagementMapper mapper;

    @GetMapping
    @Operation(summary = "Pobierz wszystkie tagi ze słownika")
    public ResponseEntity<List<TagResponse>> getAllTags() {
        List<TagEntity> tags = eventTagService.getAllTags();
        return ResponseEntity.ok(mapper.toTagResponses(tags));
    }

    @PostMapping
    @Operation(summary = "Utwórz nowy tag w słowniku")
    public ResponseEntity<TagResponse> createTag(@Valid @RequestBody CreateTagRequest request) {
        TagEntity created = eventTagService.createTag(request.name());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toTagResponse(created));
    }

    @DeleteMapping("/{tagId}")
    @Operation(summary = "Trwale usuń tag ze słownika oraz jego powiązania z wydarzeniami (tylko Administrator)")
    public ResponseEntity<Void> deleteTag(@PathVariable UUID tagId) {
        eventTagService.deleteTag(tagId);
        return ResponseEntity.noContent().build();
    }
}
