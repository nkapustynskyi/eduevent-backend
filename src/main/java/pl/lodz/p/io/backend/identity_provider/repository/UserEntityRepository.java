package pl.lodz.p.io.backend.identity_provider.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;

import java.util.List;
import java.util.UUID;

public interface UserEntityRepository extends JpaRepository<UserEntity, UUID> {
    default List<UserEntity> findByEmails(List<String> emails) {
        return List.of();
    }

    default List<UserEntity> findByIds(List<UUID> ids) {
        return List.of();
    }

    default List<UserEntity> findByNameFuzzy(String name) {
        return List.of();
    }
}
