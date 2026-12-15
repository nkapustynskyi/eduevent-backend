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

@Table(name = "password_reset_token")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PasswordResetTokenEntity extends AbstractEntity {
    @Column(name = "token", nullable = false)
    private String token;

    @ManyToOne
    private UserEntity user;

    @Column(name = "expiry_date", nullable = false)
    private LocalDateTime expiryDate;

    @Column(name = "used", nullable = false)
    private boolean used;

    public boolean isValid() {
        return false;
    }

    @Builder
    public PasswordResetTokenEntity(
        UUID id,
        Instant createdAt,
        Instant updatedAt,
        String token,
        UserEntity user,
        LocalDateTime expiryDate,
        boolean used
    ) {
        super(id, createdAt, updatedAt);
        this.token = token;
        this.user = user;
        this.expiryDate = expiryDate;
        this.used = used;
    }
}
