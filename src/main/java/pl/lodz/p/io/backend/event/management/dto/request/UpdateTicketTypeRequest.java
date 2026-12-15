package pl.lodz.p.io.backend.event.management.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record UpdateTicketTypeRequest(
        @Pattern(regexp = ".*\\S.*", flags = Pattern.Flag.DOTALL, message = "must not be blank")
        @Size(max = 255)
        String name,
        @PositiveOrZero
        Float price
) {
}
