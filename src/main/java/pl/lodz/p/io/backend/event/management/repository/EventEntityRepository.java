package pl.lodz.p.io.backend.event.management.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pl.lodz.p.io.backend.event.filter.service.filter.EventFilter;
import pl.lodz.p.io.backend.event.management.entity.EventEntity;
import pl.lodz.p.io.backend.event.management.model.RoleInEvent;

import java.util.List;
import java.util.UUID;

@Repository
public interface EventEntityRepository extends JpaRepository<EventEntity, UUID>, JpaSpecificationExecutor<EventEntity> {

    default List<EventEntity> filter(EventFilter filter) {
        return findAll(filter.toSpecification());
    }

    @Query("SELECT DISTINCT e FROM EventEntity e JOIN e.userRoles r WHERE r.user.id = :userId AND r.role = :role")
    List<EventEntity> findAllByUserIdAndRole(@Param("userId") UUID userId, @Param("role") RoleInEvent role);
}
