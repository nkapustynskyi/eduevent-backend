package pl.lodz.p.io.backend.event.management.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record UpdateEventTermRequest(
        @Pattern(regexp = ".*\\S.*", flags = Pattern.Flag.DOTALL, message = "must not be blank")
        @Size(max = 255)
        String name,
        @Size(max = 5000)
        String description,
        @Pattern(regexp = ".*\\S.*", flags = Pattern.Flag.DOTALL, message = "must not be blank")
        @Size(max = 255)
        String location,
        LocalDateTime start,
        LocalDateTime end,
        @Min(1)
        Integer seatLimit,
        LocalDateTime registrationEnd
) {
}
