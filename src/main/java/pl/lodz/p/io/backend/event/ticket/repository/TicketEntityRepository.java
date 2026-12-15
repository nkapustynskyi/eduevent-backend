package pl.lodz.p.io.backend.event.ticket.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import pl.lodz.p.io.backend.event.filter.service.filter.TicketFilter;
import pl.lodz.p.io.backend.event.ticket.entity.TicketEntity;

import java.util.List;
import java.util.UUID;

@Repository
public interface TicketEntityRepository
        extends JpaRepository<TicketEntity, UUID>, JpaSpecificationExecutor<TicketEntity> {

    boolean existsByTicketTypeId(UUID ticketTypeId);

    default List<TicketEntity> filter(TicketFilter filter) {
        return findAll(filter.toSpecification());
    }
}
