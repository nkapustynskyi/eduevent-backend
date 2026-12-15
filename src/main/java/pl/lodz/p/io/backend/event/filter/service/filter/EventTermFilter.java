package pl.lodz.p.io.backend.event.filter.service.filter;

import org.springframework.data.jpa.domain.Specification;
import pl.lodz.p.io.backend.event.management.entity.EventTermEntity;

public interface EventTermFilter {
    Specification<EventTermEntity> toSpecification();
}
