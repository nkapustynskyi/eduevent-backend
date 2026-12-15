package pl.lodz.p.io.backend.site_administration.rest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import pl.lodz.p.io.backend.site_administration.dto.request.ReportFilter;
import pl.lodz.p.io.backend.site_administration.dto.response.ReportResult;
import pl.lodz.p.io.backend.site_administration.model.ReportExportFormat;
import pl.lodz.p.io.backend.site_administration.service.ReportingService;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@RestController
@RequestMapping("/api/v1/reporting")
@RequiredArgsConstructor
public class ReportingController {

    private final ReportingService reportingService;

    @GetMapping
    public ResponseEntity<ReportResult> generateReport(@Valid @ModelAttribute ReportFilter filter) {
        return ResponseEntity.ok(reportingService.generateReport(filter));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportReport(
            @Valid @ModelAttribute ReportFilter filter,
            @RequestParam(defaultValue = "CSV") ReportExportFormat format
    ) {
        byte[] report = reportingService.exportReport(filter, format);
        MediaType contentType = format == ReportExportFormat.CSV
                ? new MediaType("text", "csv", StandardCharsets.UTF_8)
                : MediaType.APPLICATION_JSON;
        String fileName = "report." + format.name().toLowerCase(Locale.ROOT);

        return ResponseEntity.ok()
                .contentType(contentType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(fileName).build().toString())
                .body(report);
    }
}
