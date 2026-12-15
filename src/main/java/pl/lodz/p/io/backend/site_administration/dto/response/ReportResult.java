package pl.lodz.p.io.backend.site_administration.dto.response;

public record ReportResult(
        long eventCount,
        long registrationCount,
        long visitCount
) {
}
