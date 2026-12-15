package pl.lodz.p.io.backend.event.management.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddHelperRequest(
        @NotNull UUID userId
) {
}
