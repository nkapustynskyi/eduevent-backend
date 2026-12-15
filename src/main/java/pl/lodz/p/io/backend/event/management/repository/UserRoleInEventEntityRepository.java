package pl.lodz.p.io.backend.event.management.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pl.lodz.p.io.backend.event.management.entity.UserRoleInEventEntity;
import pl.lodz.p.io.backend.event.management.model.RoleInEvent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRoleInEventEntityRepository extends JpaRepository<UserRoleInEventEntity, UUID> {

    List<UserRoleInEventEntity> findAllByEventIdAndRole(UUID eventId, RoleInEvent role);

    Optional<UserRoleInEventEntity> findByEventIdAndUserIdAndRole(UUID eventId, UUID userId, RoleInEvent role);

    boolean existsByEventIdAndUserIdAndRole(UUID eventId, UUID userId, RoleInEvent role);
}
