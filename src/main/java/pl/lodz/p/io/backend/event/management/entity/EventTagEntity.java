package pl.lodz.p.io.backend.event.management.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.*;
import pl.lodz.p.io.backend.common.AbstractEntity;

import java.time.Instant;
import java.util.UUID;

@Table(
        name = "event_tag_entity",
        uniqueConstraints = @UniqueConstraint(
                name = "uc_event_tag_event_tag",
                columnNames = {"event_id", "tag_id"}
        )
)
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventTagEntity extends AbstractEntity {

    @ManyToOne(optional = false)
    private EventEntity event;

    @ManyToOne(optional = false)
    private TagEntity tag;

    @Builder
    public EventTagEntity(UUID id, Instant createdAt, Instant updatedAt, EventEntity event, TagEntity tag) {
        super(id, createdAt, updatedAt);
        this.event = event;
        this.tag = tag;
    }
}
