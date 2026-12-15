package pl.lodz.p.io.backend.event.management.dto.request;

import jakarta.validation.constraints.NotNull;
import pl.lodz.p.io.backend.event.management.model.EventStatus;

public record ChangeEventStateRequest(
        @NotNull EventStatus status
) {
}
