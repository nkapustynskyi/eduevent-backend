package pl.lodz.p.io.backend.event.registration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Service;
import pl.lodz.p.io.backend.event.filter.service.filter.EventFilter;
import pl.lodz.p.io.backend.event.filter.service.filter.RegistrationFilter;
import pl.lodz.p.io.backend.event.management.entity.EventEntity;
import pl.lodz.p.io.backend.event.registration.entity.RegistrationEntity;

import java.util.List;
import java.util.UUID;

@Service
public interface RegistrationEntityRepository extends JpaRepository<RegistrationEntity, UUID>, JpaSpecificationExecutor<RegistrationEntity> {
    default List<RegistrationEntity> filter(RegistrationFilter filter) {
        return findAll(filter.toSpecification());
    }
}
