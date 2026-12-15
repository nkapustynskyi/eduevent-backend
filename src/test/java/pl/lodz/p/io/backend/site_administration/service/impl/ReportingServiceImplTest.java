package pl.lodz.p.io.backend.site_administration.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.lodz.p.io.backend.common.ForbiddenException;
import pl.lodz.p.io.backend.common.UnauthorizedException;
import pl.lodz.p.io.backend.event.attendance.model.TicketCheckState;
import pl.lodz.p.io.backend.event.management.model.RoleInEvent;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.identity_provider.service.CurrentUserProvider;
import pl.lodz.p.io.backend.site_administration.dto.request.ReportFilter;
import pl.lodz.p.io.backend.site_administration.dto.response.ReportResult;
import pl.lodz.p.io.backend.site_administration.model.ReportExportFormat;
import pl.lodz.p.io.backend.site_administration.repository.ReportingRepository;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportingServiceImplTest {

    private static final LocalDate FROM = LocalDate.of(2026, 1, 1);
    private static final LocalDate TO = LocalDate.of(2026, 1, 31);
    private static final UUID TAG_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Mock
    private ReportingRepository reportingRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    private ReportingServiceImpl service;
    private UserEntity user;

    @BeforeEach
    void setUp() {
        service = new ReportingServiceImpl(reportingRepository, currentUserProvider, new ObjectMapper());
        user = UserEntity.builder()
                .id(UUID.fromString("22222222-2222-2222-2222-222222222222"))
                .build();
    }

    @Test
    void adminGetsSystemReportWithSelectedFilters() {
        authenticate(true);
        stubCounts(null);

        ReportResult result = service.generateReport(filter());

        assertThat(result).isEqualTo(new ReportResult(4, 12, 9));
        verify(reportingRepository).countEvents(from(), toExclusive(), TAG_ID, null, RoleInEvent.ORGANIZER);
        verify(reportingRepository).countRegistrations(from(), toExclusive(), TAG_ID, null, RoleInEvent.ORGANIZER);
        verify(reportingRepository).countValidVisits(
                from(), toExclusive(), TAG_ID, null, RoleInEvent.ORGANIZER, TicketCheckState.VALID);
        verify(reportingRepository, never()).hasOrganizerRole(any(), any());
    }

    @Test
    void organizerGetsReportScopedToTheirOwnEvents() {
        authenticate(false);
        when(reportingRepository.hasOrganizerRole(user.getId(), RoleInEvent.ORGANIZER)).thenReturn(true);
        stubCounts(user.getId());

        ReportResult result = service.generateReport(filter());

        assertThat(result).isEqualTo(new ReportResult(4, 12, 9));
        verify(reportingRepository).countEvents(
                from(), toExclusive(), TAG_ID, user.getId(), RoleInEvent.ORGANIZER);
        verify(reportingRepository).countRegistrations(
                from(), toExclusive(), TAG_ID, user.getId(), RoleInEvent.ORGANIZER);
        verify(reportingRepository).countValidVisits(
                from(), toExclusive(), TAG_ID, user.getId(), RoleInEvent.ORGANIZER, TicketCheckState.VALID);
    }

    @Test
    void unauthenticatedUserCannotGenerateReport() {
        when(currentUserProvider.isAuthenticated()).thenReturn(false);

        assertThatThrownBy(() -> service.generateReport(filter()))
                .isInstanceOf(UnauthorizedException.class);

        verifyNoInteractions(reportingRepository);
    }

    @Test
    void authenticatedNonOrganizerCannotGenerateReport() {
        authenticate(false);
        when(reportingRepository.hasOrganizerRole(user.getId(), RoleInEvent.ORGANIZER)).thenReturn(false);

        assertThatThrownBy(() -> service.generateReport(filter()))
                .isInstanceOf(ForbiddenException.class);

        verify(reportingRepository).hasOrganizerRole(user.getId(), RoleInEvent.ORGANIZER);
        verifyNoMoreInteractions(reportingRepository);
    }

    @Test
    void exportsReportAsCsv() {
        authenticate(true);
        stubCounts(null);

        byte[] exported = service.exportReport(filter(), ReportExportFormat.CSV);

        assertThat(new String(exported, StandardCharsets.UTF_8))
                .isEqualTo("eventCount,registrationCount,visitCount\n4,12,9\n");
    }

    @Test
    void exportsReportAsJson() throws Exception {
        authenticate(true);
        stubCounts(null);

        JsonNode exported = new ObjectMapper().readTree(service.exportReport(filter(), ReportExportFormat.JSON));

        assertThat(exported.get("eventCount").asLong()).isEqualTo(4);
        assertThat(exported.get("registrationCount").asLong()).isEqualTo(12);
        assertThat(exported.get("visitCount").asLong()).isEqualTo(9);
    }

    private void authenticate(boolean admin) {
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.of(user));
        when(currentUserProvider.isAdmin()).thenReturn(admin);
    }

    private void stubCounts(UUID organizerId) {
        when(reportingRepository.countEvents(from(), toExclusive(), TAG_ID, organizerId, RoleInEvent.ORGANIZER))
                .thenReturn(4L);
        when(reportingRepository.countRegistrations(from(), toExclusive(), TAG_ID, organizerId, RoleInEvent.ORGANIZER))
                .thenReturn(12L);
        when(reportingRepository.countValidVisits(
                from(), toExclusive(), TAG_ID, organizerId, RoleInEvent.ORGANIZER, TicketCheckState.VALID))
                .thenReturn(9L);
    }

    private ReportFilter filter() {
        return new ReportFilter(FROM, TO, TAG_ID);
    }

    private LocalDateTime from() {
        return FROM.atStartOfDay();
    }

    private LocalDateTime toExclusive() {
        return TO.plusDays(1).atStartOfDay();
    }
}
