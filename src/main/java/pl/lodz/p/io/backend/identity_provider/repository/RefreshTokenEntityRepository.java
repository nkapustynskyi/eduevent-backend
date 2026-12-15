package pl.lodz.p.io.backend.identity_provider.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.lodz.p.io.backend.identity_provider.entity.RefreshTokenEntity;

import java.util.UUID;

public interface RefreshTokenEntityRepository extends JpaRepository<RefreshTokenEntity, UUID> {
    RefreshTokenEntity findByToken(String value);

    default void revokeAllForUser(UUID id) {
        
    }

    default void revoke(UUID id) {

    }
}
