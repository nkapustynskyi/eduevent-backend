package pl.lodz.p.io.backend.notification.entity;

import jakarta.persistence.*;
import lombok.*;
import pl.lodz.p.io.backend.common.AbstractEntity;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.notification.model.NotificationStatus;

import java.time.Instant;
import java.util.UUID;

@Table(name = "user_notification")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserNotificationEntity extends AbstractEntity {

    @ManyToOne(optional = false)
    private UserEntity user;

    @ManyToOne(optional = false)
    private InAppNotificationEntity notification;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private NotificationStatus status;

    @Builder
    public UserNotificationEntity(UUID id, Instant createdAt, Instant updatedAt, UserEntity user, InAppNotificationEntity notification, NotificationStatus status) {
        super(id, createdAt, updatedAt);
        this.user = user;
        this.notification = notification;
        this.status = status;
    }
}
