package pl.lodz.p.io.backend.site_administration.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import pl.lodz.p.io.backend.event.attendance.entity.TicketCheckEntity;
import pl.lodz.p.io.backend.event.attendance.model.TicketCheckState;
import pl.lodz.p.io.backend.event.management.entity.EventEntity;
import pl.lodz.p.io.backend.event.management.model.RoleInEvent;
import pl.lodz.p.io.backend.event.registration.entity.RegistrationEntity;

import java.time.LocalDateTime;
import java.util.UUID;

public interface ReportingRepository extends Repository<EventEntity, UUID> {

    @Query("""
            SELECT CASE WHEN COUNT(roleAssignment) > 0 THEN true ELSE false END
            FROM UserRoleInEventEntity roleAssignment
            WHERE roleAssignment.user.id = :userId AND roleAssignment.role = :role
            """)
    boolean hasOrganizerRole(@Param("userId") UUID userId, @Param("role") RoleInEvent role);

    @Query("""
            SELECT COUNT(DISTINCT event.id)
            FROM EventEntity event JOIN event.terms term
            WHERE term.start >= :from AND term.start < :toExclusive
              AND (:tagId IS NULL OR EXISTS (
                    SELECT eventTag.id FROM EventTagEntity eventTag
                    WHERE eventTag.event = event AND eventTag.tag.id = :tagId
              ))
              AND (:organizerId IS NULL OR EXISTS (
                    SELECT roleAssignment.id FROM UserRoleInEventEntity roleAssignment
                    WHERE roleAssignment.event = event
                      AND roleAssignment.user.id = :organizerId
                      AND roleAssignment.role = :organizerRole
              ))
            """)
    long countEvents(
            @Param("from") LocalDateTime from,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("tagId") UUID tagId,
            @Param("organizerId") UUID organizerId,
            @Param("organizerRole") RoleInEvent organizerRole
    );

    @Query("""
            SELECT COUNT(DISTINCT registration.id)
            FROM RegistrationEntity registration
            JOIN registration.eventTerm term JOIN term.event event
            WHERE term.start >= :from AND term.start < :toExclusive
              AND (:tagId IS NULL OR EXISTS (
                    SELECT eventTag.id FROM EventTagEntity eventTag
                    WHERE eventTag.event = event AND eventTag.tag.id = :tagId
              ))
              AND (:organizerId IS NULL OR EXISTS (
                    SELECT roleAssignment.id FROM UserRoleInEventEntity roleAssignment
                    WHERE roleAssignment.event = event
                      AND roleAssignment.user.id = :organizerId
                      AND roleAssignment.role = :organizerRole
              ))
            """)
    long countRegistrations(
            @Param("from") LocalDateTime from,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("tagId") UUID tagId,
            @Param("organizerId") UUID organizerId,
            @Param("organizerRole") RoleInEvent organizerRole
    );

    @Query("""
            SELECT COUNT(DISTINCT checkRecord.id)
            FROM TicketCheckEntity checkRecord
            JOIN checkRecord.ticket ticket
            JOIN ticket.registration registration
            JOIN registration.eventTerm term JOIN term.event event
            WHERE checkRecord.checkState = :validState
              AND term.start >= :from AND term.start < :toExclusive
              AND (:tagId IS NULL OR EXISTS (
                    SELECT eventTag.id FROM EventTagEntity eventTag
                    WHERE eventTag.event = event AND eventTag.tag.id = :tagId
              ))
              AND (:organizerId IS NULL OR EXISTS (
                    SELECT roleAssignment.id FROM UserRoleInEventEntity roleAssignment
                    WHERE roleAssignment.event = event
                      AND roleAssignment.user.id = :organizerId
                      AND roleAssignment.role = :organizerRole
              ))
            """)
    long countValidVisits(
            @Param("from") LocalDateTime from,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("tagId") UUID tagId,
            @Param("organizerId") UUID organizerId,
            @Param("organizerRole") RoleInEvent organizerRole,
            @Param("validState") TicketCheckState validState
    );
}
