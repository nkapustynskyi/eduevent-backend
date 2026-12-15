package pl.lodz.p.io.backend.event.management.entity;

import jakarta.persistence.*;
import lombok.*;
import pl.lodz.p.io.backend.common.AbstractEntity;
import pl.lodz.p.io.backend.event.attendance.entity.EventTermAttendanceCheckSessionEntity;
import pl.lodz.p.io.backend.event.registration.entity.RegistrationEntity;
import pl.lodz.p.io.backend.event.schedule.entity.ScheduleEntryEntity;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Table(name = "event_term")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventTermEntity extends AbstractEntity {

    @ManyToOne(optional = false)
    private EventEntity event;

    @OneToMany(mappedBy = "eventTerm")
    private List<RegistrationEntity> registrations = new ArrayList<>();

    @OneToMany(mappedBy = "eventTerm")
    private List<ScheduleEntryEntity> eventTermScheduleEntries = new ArrayList<>();

    @OneToMany(mappedBy = "eventTerm")
    private List<EventTermAttendanceCheckSessionEntity> attendanceCheckSessions = new ArrayList<>();

    @OneToMany(mappedBy = "eventTerm", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<EventTermTicketTypeEntity> ticketTypes = new ArrayList<>();

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "location", nullable = false)
    private String location;

    @Column(name = "start_date", nullable = false)
    private LocalDateTime start;

    @Column(name = "end_date", nullable = false)
    private LocalDateTime end;

    @Column(name = "seat_limit", nullable = false)
    private int seatLimit;

    // kiedy rejestracja się zamyka
    @Column(name = "registration_end_date")
    private LocalDateTime registrationEnd;

    @Builder
    public EventTermEntity(
            UUID id,
            Instant createdAt,
            Instant updatedAt,
            EventEntity event,
            List<RegistrationEntity> registrations,
            List<ScheduleEntryEntity> eventTermScheduleEntries,
            List<EventTermAttendanceCheckSessionEntity> attendanceCheckSessions,
            List<EventTermTicketTypeEntity> ticketTypes,
            String name,
            String description,
            String location,
            LocalDateTime start,
            LocalDateTime end,
            int seatLimit,
            LocalDateTime registrationEnd
    ) {
        super(id, createdAt, updatedAt);
        this.event = event;
        this.registrations = registrations != null ? registrations : new ArrayList<>();
        this.eventTermScheduleEntries = eventTermScheduleEntries != null ? eventTermScheduleEntries : new ArrayList<>();
        this.attendanceCheckSessions = attendanceCheckSessions != null ? attendanceCheckSessions : new ArrayList<>();
        this.ticketTypes = ticketTypes != null ? ticketTypes : new ArrayList<>();
        this.name = name;
        this.description = description;
        this.location = location;
        this.start = start;
        this.end = end;
        this.seatLimit = seatLimit;
        this.registrationEnd = registrationEnd;
    }
}
