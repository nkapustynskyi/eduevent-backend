package pl.lodz.p.io.backend.identity_provider.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pl.lodz.p.io.backend.common.AbstractEntity;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Table(name = "refresh_token")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RefreshTokenEntity extends AbstractEntity {
    @Column(name = "token", nullable = false)
    private String token;

    @ManyToOne
    private UserEntity user;

    @Column(name = "expiry_date", nullable = false)
    private LocalDateTime expiryDate;

    @Column(name = "is_revoked", nullable = false)
    private boolean revoked;

    public boolean isValid() {
        return false;
    }

    @Builder
    public RefreshTokenEntity(
        UUID id,
        Instant createdAt,
        Instant updatedAt,
        String token,
        UserEntity user,
        LocalDateTime expiryDate,
        boolean revoked
    ) {
        super(id, createdAt, updatedAt);
        this.token = token;
        this.user = user;
        this.expiryDate = expiryDate;
        this.revoked = revoked;
    }
}
