package pl.lodz.p.io.backend.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import pl.lodz.p.io.backend.common.AbstractEntity;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;

import java.time.Instant;
import java.util.UUID;

@Table(name = "user_device")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserDeviceEntity extends AbstractEntity {
    @ManyToOne(optional = false)
    private UserEntity user;

    @NotBlank
    @Column(name = "token", nullable = false, unique = true)
    private String token;

    @Column(name = "last_used_at", nullable = false)
    private Instant lastUsedAt;

    @Builder
    public UserDeviceEntity(UUID id, Instant createdAt, Instant updatedAt, UserEntity user, String token, Instant lastUsedAt) {
        super(id, createdAt, updatedAt);
        this.user = user;
        this.token = token;
        this.lastUsedAt = lastUsedAt;
    }
}
