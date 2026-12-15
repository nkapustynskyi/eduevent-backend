package pl.lodz.p.io.backend.event.filter.service.filter;

import org.springframework.data.jpa.domain.Specification;
import pl.lodz.p.io.backend.event.ticket.entity.TicketEntity;

public interface TicketFilter {
    Specification<TicketEntity> toSpecification();
}
