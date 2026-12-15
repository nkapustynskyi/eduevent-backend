package pl.lodz.p.io.backend.notification.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record EmailAttachment(
        @NotBlank String name,
        @NotEmpty @NotNull byte[] content
) {
}
