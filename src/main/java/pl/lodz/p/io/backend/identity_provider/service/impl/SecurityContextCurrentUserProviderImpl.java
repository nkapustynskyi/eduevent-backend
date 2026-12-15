package pl.lodz.p.io.backend.identity_provider.service.impl;

import org.springframework.stereotype.Service;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.identity_provider.service.CurrentUserProvider;

import java.util.Optional;

@Service
public class SecurityContextCurrentUserProviderImpl implements CurrentUserProvider {
    @Override
    public Optional<UserEntity> getCurrentUser() {
        return Optional.empty();
    }

    @Override
    public boolean isAuthenticated() {
        return false;
    }

    @Override
    public boolean isAdmin() {
        return false;
    }
}
