package pl.lodz.p.io.backend.event.schedule.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.*;
import pl.lodz.p.io.backend.common.AbstractEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermEntity;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Table(name = "schedule_entry")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleEntryEntity extends AbstractEntity {

    @ManyToOne(optional = false)
    private EventTermEntity eventTerm;

    @Column(name = "start_datetime", nullable = false)
    private LocalDateTime start;

    @Column(name = "end_datetime", nullable = false)
    private LocalDateTime end;

    @Column(name = "activity_name", nullable = false)
    private String activityName;

    @Builder
    public ScheduleEntryEntity(UUID id, Instant createdAt, Instant updatedAt, EventTermEntity eventTerm, LocalDateTime start, LocalDateTime end, String activityName) {
        super(id, createdAt, updatedAt);
        this.eventTerm = eventTerm;
        this.start = start;
        this.end = end;
        this.activityName = activityName;
    }
}
