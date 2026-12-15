package pl.lodz.p.io.backend.event.management.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

public record CreateEventRequest(
        @NotBlank @Size(max = 255) String name,
        @Size(max = 10000) String description,
        Set<@NotNull UUID> tagIds,
        Set<@NotBlank @Size(max = 64) String> newTagNames
) {
}
