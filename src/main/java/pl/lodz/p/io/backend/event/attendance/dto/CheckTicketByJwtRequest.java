package pl.lodz.p.io.backend.event.attendance.dto;

import jakarta.validation.constraints.NotEmpty;

public record CheckTicketByJwtRequest(@NotEmpty String jwt) {
}
