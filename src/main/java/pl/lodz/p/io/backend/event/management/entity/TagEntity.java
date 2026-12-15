package pl.lodz.p.io.backend.event.management.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.*;
import pl.lodz.p.io.backend.common.AbstractEntity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Table(name = "tag")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TagEntity extends AbstractEntity {

    @OneToMany(mappedBy = "tag")
    private List<EventTagEntity> eventTags = new ArrayList<>();

    @Column(name = "name", nullable = false)
    private String name;

    @Builder
    public TagEntity(UUID id, Instant createdAt, Instant updatedAt, List<EventTagEntity> eventTags, String name) {
        super(id, createdAt, updatedAt);
        this.eventTags = eventTags != null ? eventTags : new ArrayList<>();
        this.name = name;
    }
}
