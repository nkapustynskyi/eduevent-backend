package pl.lodz.p.io.backend.event.management.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateTicketTypeRequest(
        @NotBlank @Size(max = 255) String name,
        @NotNull @PositiveOrZero Float price
) {
}
