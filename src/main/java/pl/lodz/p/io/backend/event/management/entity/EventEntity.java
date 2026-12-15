package pl.lodz.p.io.backend.event.management.entity;

import jakarta.persistence.*;
import lombok.*;
import pl.lodz.p.io.backend.common.AbstractEntity;
import pl.lodz.p.io.backend.event.management.model.EventStatus;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "event")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventEntity extends AbstractEntity {

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<UserRoleInEventEntity> userRoles = new ArrayList<>();

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<EventTermEntity> terms = new ArrayList<>();

    @OneToMany(mappedBy = "event")
    private List<EventTagEntity> eventTags = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "event_status", nullable = false)
    private EventStatus status;

    @Builder
    public EventEntity(
            UUID id,
            Instant createdAt,
            Instant updatedAt,
            String name,
            String description,
            List<UserRoleInEventEntity> userRoles,
            List<EventTermEntity> terms,
            List<EventTagEntity> eventTags,
            EventStatus status
    ) {
        super(id, createdAt, updatedAt);
        this.name = name;
        this.description = description;
        this.userRoles = userRoles != null ? userRoles : new ArrayList<>();
        this.terms = terms != null ? terms : new ArrayList<>();
        this.eventTags = eventTags != null ? eventTags : new ArrayList<>();
        this.status = status;
    }
}
