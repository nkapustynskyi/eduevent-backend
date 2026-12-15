package pl.lodz.p.io.backend.site_administration.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.lodz.p.io.backend.common.ForbiddenException;
import pl.lodz.p.io.backend.common.UnauthorizedException;
import pl.lodz.p.io.backend.event.management.model.RoleInEvent;
import pl.lodz.p.io.backend.event.attendance.model.TicketCheckState;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.identity_provider.service.CurrentUserProvider;
import pl.lodz.p.io.backend.site_administration.dto.request.ReportFilter;
import pl.lodz.p.io.backend.site_administration.dto.response.ReportResult;
import pl.lodz.p.io.backend.site_administration.model.ReportExportFormat;
import pl.lodz.p.io.backend.site_administration.repository.ReportingRepository;
import pl.lodz.p.io.backend.site_administration.service.ReportingService;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReportingServiceImpl implements ReportingService {

    private final ReportingRepository reportingRepository; //czyta agregowane dane
    private final CurrentUserProvider currentUserProvider; //informacje o current user
    private final ObjectMapper objectMapper; // result to JSON

    @Override
    @Transactional(readOnly = true)
    public ReportResult generateReport(ReportFilter filter) {
        UUID organizerId = resolveOrganizerScope();
        LocalDateTime from = filter.from().atStartOfDay();
        LocalDateTime toExclusive = filter.to().plusDays(1).atStartOfDay();
        RoleInEvent organizerRole = RoleInEvent.ORGANIZER;

        return new ReportResult(
                reportingRepository.countEvents(from, toExclusive, filter.tagId(), organizerId, organizerRole),
                reportingRepository.countRegistrations(from, toExclusive, filter.tagId(), organizerId, organizerRole),
                reportingRepository.countValidVisits(
                        from, toExclusive, filter.tagId(), organizerId, organizerRole, TicketCheckState.VALID)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportReport(ReportFilter filter, ReportExportFormat format) {
        ReportResult result = generateReport(filter);
        if (format == ReportExportFormat.CSV) {
            String csv = "eventCount,registrationCount,visitCount\n"
                    + result.eventCount() + ","
                    + result.registrationCount() + ","
                    + result.visitCount() + "\n";
            return csv.getBytes(StandardCharsets.UTF_8);
        }

        try {
            return objectMapper.writeValueAsBytes(result);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize the report as JSON", exception);
        }
    }

    private UUID resolveOrganizerScope() {
        if (!currentUserProvider.isAuthenticated()) {
            throw new UnauthorizedException("Authentication is required to view reports");
        }

        UserEntity user = currentUserProvider.getCurrentUser()
                .orElseThrow(() -> new UnauthorizedException("Authenticated user context is unavailable"));

        if (currentUserProvider.isAdmin()) {
            return null;
        }

        if (!reportingRepository.hasOrganizerRole(user.getId(), RoleInEvent.ORGANIZER)) {
            throw new ForbiddenException("Only administrators and organizers can view reports");
        }

        return user.getId();
    }
}
