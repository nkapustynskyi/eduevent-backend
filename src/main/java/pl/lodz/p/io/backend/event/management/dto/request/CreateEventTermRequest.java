package pl.lodz.p.io.backend.event.management.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public record CreateEventTermRequest(
        @NotBlank @Size(max = 255) String name,
        @Size(max = 5000) String description,
        @NotBlank @Size(max = 255) String location,
        @NotNull LocalDateTime start,
        @NotNull LocalDateTime end,
        @Min(1) int seatLimit,
        LocalDateTime registrationEnd,
        List<@NotNull @Valid CreateTicketTypeRequest> ticketTypes
) {
}
