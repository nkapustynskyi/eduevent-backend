package pl.lodz.p.io.backend.identity_provider.service;

import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;

import java.util.UUID;

public interface UserService {
    UserEntity createAccount(String email, String password, String firstName, String lastName);

    UserEntity updateAccount(UUID id, String email, String firstName, String lastName, String password);

    UserEntity getById(UUID id);
}
