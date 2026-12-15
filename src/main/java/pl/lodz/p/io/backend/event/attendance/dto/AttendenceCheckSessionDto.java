package pl.lodz.p.io.backend.event.attendance.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotNull;

public record AttendenceCheckSessionDto(
    @NotNull UUID id,
    @NotNull List<TicketCheckDto> ticketChecks,
    @NotNull UUID employeeId,
    @NotNull LocalDateTime start,
    @Nullable LocalDateTime end
) {
}
