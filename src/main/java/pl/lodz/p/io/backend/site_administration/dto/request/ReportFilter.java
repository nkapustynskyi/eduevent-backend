package pl.lodz.p.io.backend.site_administration.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.AssertTrue;

import java.time.LocalDate;
import java.util.UUID;

public record ReportFilter(
        @NotNull LocalDate from,
        @NotNull LocalDate to,
        UUID tagId
) {
    @AssertTrue(message = "The start date must not be after the end date")
    public boolean isDateRangeValid() {
        return from == null || to == null || !from.isAfter(to);
    }
}
