package pl.lodz.p.io.backend.notification.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.lodz.p.io.backend.notification.entity.UserDeviceEntity;

import java.util.List;
import java.util.UUID;

public interface UserDeviceRepository extends JpaRepository<UserDeviceEntity, UUID> {

    void deleteByToken(String token);

    List<UserDeviceEntity> findAllByUser_Id(UUID userId);

    boolean existsByUser_IdAndToken(UUID userId, String token);
}
