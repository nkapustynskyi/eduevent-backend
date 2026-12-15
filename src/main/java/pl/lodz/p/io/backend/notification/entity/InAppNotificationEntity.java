package pl.lodz.p.io.backend.notification.entity;

import jakarta.persistence.*;
import lombok.*;
import pl.lodz.p.io.backend.common.AbstractEntity;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.notification.model.NotificationStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Table(name = "notification")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InAppNotificationEntity extends AbstractEntity {

    @OneToMany(mappedBy = "notification")
    private List<UserNotificationEntity> userNotifications;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "content", nullable = false)
    private String content;

    @Builder
    public InAppNotificationEntity(UUID id, Instant createdAt, Instant updatedAt, List<UserNotificationEntity> userNotifications, String title, String content) {
        super(id, createdAt, updatedAt);
        this.userNotifications = userNotifications;
        this.title = title;
        this.content = content;
    }
}
