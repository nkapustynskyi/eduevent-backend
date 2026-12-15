package pl.lodz.p.io.backend.identity_provider.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import lombok.*;
import pl.lodz.p.io.backend.common.AbstractEntity;
import pl.lodz.p.io.backend.event.management.entity.UserRoleInEventEntity;
import pl.lodz.p.io.backend.identity_provider.model.UserRole;
import pl.lodz.p.io.backend.notification.entity.UserNotificationEntity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Table(name = "application_user")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserEntity extends AbstractEntity {
    @OneToMany(mappedBy = "user")
    private List<UserNotificationEntity> inAppNotifications;

    @OneToMany(mappedBy = "user")
    private List<UserRoleInEventEntity> rolesInEvents;

    @OneToMany(mappedBy = "user")
    private List<PasswordResetTokenEntity> passwordResetTokens;

    @OneToMany(mappedBy = "user")
    private List<RefreshTokenEntity> refreshTokens;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Column(name = "photo_url", nullable = false)
    private String photoUrl;

    @Email
    @Column(name = "email", nullable = false)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private UserRole role;

    @Column(name = "is_enabled", nullable = false)
    private boolean enabled;

    public void updateProfile() {

    }

    public void activate() {

    }

    public void deactivate() {

    }

    @Builder
    public UserEntity(
        UUID id,
        Instant createdAt,
        Instant updatedAt,
        List<UserNotificationEntity> inAppNotifications,
        List<UserRoleInEventEntity> rolesInEvents,
        List<PasswordResetTokenEntity> passwordResetTokens,
        List<RefreshTokenEntity> refreshTokens,
        String firstName,
        String lastName,
        String photoUrl,
        String email,
        String passwordHash,
        UserRole role,
        boolean enabled
    ) {
        super(id, createdAt, updatedAt);
        this.inAppNotifications = inAppNotifications;
        this.rolesInEvents = rolesInEvents;
        this.passwordResetTokens = passwordResetTokens;
        this.refreshTokens = refreshTokens;
        this.firstName = firstName;
        this.lastName = lastName;
        this.photoUrl = photoUrl;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.enabled = enabled;
    }
}
