package pl.lodz.p.io.backend.event.attendance.entity;

import jakarta.persistence.*;
import lombok.*;
import pl.lodz.p.io.backend.common.AbstractEntity;
import pl.lodz.p.io.backend.event.attendance.model.TicketCheckState;
import pl.lodz.p.io.backend.event.attendance.model.VerificationMethod;
import pl.lodz.p.io.backend.event.ticket.entity.TicketEntity;

import java.time.Instant;
import java.util.UUID;

@Table(name = "ticket_check")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TicketCheckEntity extends AbstractEntity {
    @ManyToOne(optional = false)
    private EventTermAttendanceCheckSessionEntity eventTermAttendanceCheckSession;

    @Enumerated(EnumType.STRING)
    @Column(name = "check_state", nullable = false)
    private TicketCheckState checkState;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_method", nullable = false)
    private VerificationMethod method;

    @ManyToOne(optional = false)
    private TicketEntity ticket;

    @Builder
    public TicketCheckEntity(UUID id, Instant createdAt, Instant updatedAt, EventTermAttendanceCheckSessionEntity eventTermAttendanceCheckSession, TicketCheckState checkState, TicketEntity ticket, VerificationMethod method) {
        super(id, createdAt, updatedAt);
        this.eventTermAttendanceCheckSession = eventTermAttendanceCheckSession;
        this.checkState = checkState;
        this.ticket = ticket;
        this.method = method;
    }
}
