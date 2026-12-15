package pl.lodz.p.io.backend.identity_provider.service;

import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;

import java.util.Optional;

public interface CurrentUserProvider {
    Optional<UserEntity> getCurrentUser();

    boolean isAuthenticated();

    boolean isAdmin();
}
