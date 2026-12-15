package pl.lodz.p.io.backend.event.management.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTagRequest(
        @NotBlank @Size(min = 1, max = 64) String name
) {
}
