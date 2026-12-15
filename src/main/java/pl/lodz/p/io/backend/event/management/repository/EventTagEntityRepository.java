package pl.lodz.p.io.backend.event.management.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pl.lodz.p.io.backend.event.management.entity.EventTagEntity;

import java.util.List;
import java.util.UUID;

@Repository
public interface EventTagEntityRepository extends JpaRepository<EventTagEntity, UUID> {

    List<EventTagEntity> findAllByEventId(UUID eventId);

    void deleteAllByEventId(UUID eventId);

    void deleteAllByTagId(UUID tagId);
}
