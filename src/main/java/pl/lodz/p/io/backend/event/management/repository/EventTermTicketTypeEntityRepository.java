package pl.lodz.p.io.backend.event.management.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pl.lodz.p.io.backend.event.management.entity.EventTermTicketTypeEntity;

import java.util.List;
import java.util.UUID;

@Repository
public interface EventTermTicketTypeEntityRepository extends JpaRepository<EventTermTicketTypeEntity, UUID> {

    List<EventTermTicketTypeEntity> findAllByEventTermId(UUID eventTermId);

    long countByEventTermId(UUID eventTermId);
}
