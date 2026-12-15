package pl.lodz.p.io.backend.event.management.entity;

import jakarta.persistence.*;
import lombok.*;
import pl.lodz.p.io.backend.common.AbstractEntity;
import pl.lodz.p.io.backend.event.management.model.RoleInEvent;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;

import java.time.Instant;
import java.util.UUID;

@Table(
        name = "user_role_in_event",
        uniqueConstraints = @UniqueConstraint(
                name = "uc_user_role_in_event_user_event_role",
                columnNames = {"user_id", "event_id", "role"}
        )
)
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserRoleInEventEntity extends AbstractEntity {

    @ManyToOne(optional = false)
    private UserEntity user;

    @ManyToOne(optional = false)
    private EventEntity event;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private RoleInEvent role;

    @Builder
    public UserRoleInEventEntity(UUID id, Instant createdAt, Instant updatedAt, UserEntity user, EventEntity event, RoleInEvent role) {
        super(id, createdAt, updatedAt);
        this.user = user;
        this.event = event;
        this.role = role;
    }
}
