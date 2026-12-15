package pl.lodz.p.io.backend.event.management.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import pl.lodz.p.io.backend.event.filter.service.filter.EventTermFilter;
import pl.lodz.p.io.backend.event.management.entity.EventTermEntity;

import java.util.List;
import java.util.UUID;

@Repository
public interface EventTermEntityRepository
        extends JpaRepository<EventTermEntity, UUID>, JpaSpecificationExecutor<EventTermEntity> {

    default List<EventTermEntity> filter(EventTermFilter filter) {
        return findAll(filter.toSpecification());
    }

    List<EventTermEntity> findAllByEventId(UUID eventId);

    long countByEventId(UUID eventId);
}
