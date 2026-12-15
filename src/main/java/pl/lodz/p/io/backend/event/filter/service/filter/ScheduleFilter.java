package pl.lodz.p.io.backend.event.filter.service.filter;

import org.springframework.data.jpa.domain.Specification;
import pl.lodz.p.io.backend.event.schedule.entity.ScheduleEntryEntity;

public interface ScheduleFilter {
    Specification<ScheduleEntryEntity> toSpecification();
}
