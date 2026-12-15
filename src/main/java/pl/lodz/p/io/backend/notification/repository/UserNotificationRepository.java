package pl.lodz.p.io.backend.notification.repository;

import jakarta.validation.constraints.NotNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Service;
import pl.lodz.p.io.backend.notification.entity.UserNotificationEntity;
import pl.lodz.p.io.backend.notification.model.NotificationStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public interface UserNotificationRepository extends JpaRepository<UserNotificationEntity, UUID> {
    Optional<UserNotificationEntity> findByUserIdAndNotificationId(@NotNull UUID id, @NotNull UUID uuid);

    List<UserNotificationEntity> findAllByUserId(@NotNull UUID uuid);

    List<UserNotificationEntity> findByUserId(@NotNull UUID uuid);

    List<UserNotificationEntity> findByUserIdAndStatus(UUID userId, NotificationStatus status);
}
