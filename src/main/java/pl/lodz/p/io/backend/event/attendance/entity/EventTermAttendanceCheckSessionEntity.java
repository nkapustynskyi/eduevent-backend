package pl.lodz.p.io.backend.event.attendance.entity;

import jakarta.persistence.*;
import lombok.*;
import pl.lodz.p.io.backend.common.AbstractEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermEntity;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Table(name = "attendance_check_session")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventTermAttendanceCheckSessionEntity extends AbstractEntity {

    @ManyToOne(optional = false)
    private EventTermEntity eventTerm;

    @OneToMany
    private List<TicketCheckEntity> ticketChecks;

    @ManyToOne(optional = false)
    private UserEntity employee;

    @Column(name = "start_date", nullable = false)
    private LocalDateTime start;

    @Column(name = "end_date", nullable = true)
    private LocalDateTime end;

    @Builder
    public EventTermAttendanceCheckSessionEntity(UUID id, Instant createdAt, Instant updatedAt, EventTermEntity eventTerm, List<TicketCheckEntity> ticketChecks, UserEntity employee, LocalDateTime start, LocalDateTime end) {
        super(id, createdAt, updatedAt);
        this.eventTerm = eventTerm;
        this.ticketChecks = ticketChecks;
        this.employee = employee;
        this.start = start;
        this.end = end;
    }
}
