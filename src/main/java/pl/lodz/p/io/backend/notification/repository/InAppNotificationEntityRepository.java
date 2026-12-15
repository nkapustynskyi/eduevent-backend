package pl.lodz.p.io.backend.notification.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Service;
import pl.lodz.p.io.backend.notification.entity.InAppNotificationEntity;
import pl.lodz.p.io.backend.notification.entity.UserNotificationEntity;

import java.util.List;
import java.util.UUID;

@Service
public interface InAppNotificationEntityRepository extends JpaRepository<InAppNotificationEntity, UUID> {

    @Query("SELECT DISTINCT ian FROM InAppNotificationEntity ian JOIN ian.userNotifications un WHERE un.user.id = :userId")
    List<InAppNotificationEntity> findByUserId(UUID userId);
}
