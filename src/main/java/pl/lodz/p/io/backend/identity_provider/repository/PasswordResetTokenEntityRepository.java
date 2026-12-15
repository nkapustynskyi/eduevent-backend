package pl.lodz.p.io.backend.identity_provider.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.lodz.p.io.backend.identity_provider.entity.PasswordResetTokenEntity;

import java.util.UUID;

public interface PasswordResetTokenEntityRepository extends JpaRepository<PasswordResetTokenEntity, UUID> {
    PasswordResetTokenEntity findByToken(String value);
}
