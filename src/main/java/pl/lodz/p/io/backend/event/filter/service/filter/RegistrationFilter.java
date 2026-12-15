package pl.lodz.p.io.backend.event.filter.service.filter;

import org.springframework.data.jpa.domain.Specification;
import pl.lodz.p.io.backend.event.registration.entity.RegistrationEntity;

public interface RegistrationFilter {
    Specification<RegistrationEntity> toSpecification();
}
