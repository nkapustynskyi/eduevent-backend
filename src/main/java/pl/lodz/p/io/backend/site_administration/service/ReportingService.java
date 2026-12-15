package pl.lodz.p.io.backend.site_administration.service;

import pl.lodz.p.io.backend.site_administration.dto.request.ReportFilter;
import pl.lodz.p.io.backend.site_administration.dto.response.ReportResult;
import pl.lodz.p.io.backend.site_administration.model.ReportExportFormat;

public interface ReportingService {

    ReportResult generateReport(ReportFilter filter);

    byte[] exportReport(ReportFilter filter, ReportExportFormat format);
}
