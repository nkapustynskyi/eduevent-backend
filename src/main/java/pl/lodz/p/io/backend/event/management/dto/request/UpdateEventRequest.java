package pl.lodz.p.io.backend.event.management.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateEventRequest(
        @Pattern(regexp = ".*\\S.*", flags = Pattern.Flag.DOTALL, message = "must not be blank")
        @Size(max = 255)
        String name,
        @Size(max = 10000)
        String description
) {
}
