package pl.lodz.p.io.backend.event.schedule.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Service;
import pl.lodz.p.io.backend.event.filter.service.filter.ScheduleFilter;
import pl.lodz.p.io.backend.event.schedule.entity.ScheduleEntryEntity;

import java.util.List;
import java.util.UUID;

@Service
public interface ScheduleEntryEntityRepository
        extends JpaRepository<ScheduleEntryEntity, UUID>, JpaSpecificationExecutor<ScheduleEntryEntity> {
    default List<ScheduleEntryEntity> filter(ScheduleFilter filter) {
        return findAll(filter.toSpecification());
    }
}