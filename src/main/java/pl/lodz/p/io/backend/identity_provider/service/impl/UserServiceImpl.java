package pl.lodz.p.io.backend.identity_provider.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pl.lodz.p.io.backend.common.NotFoundException;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.identity_provider.repository.UserEntityRepository;
import pl.lodz.p.io.backend.identity_provider.service.UserService;
import pl.lodz.p.io.backend.notification.service.EmailService;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserEntityRepository userRepository;

    @Override
    public UserEntity createAccount(String email, String password, String firstName, String lastName) {
        return null;
    }

    @Override
    public UserEntity updateAccount(UUID id, String email, String firstName, String lastName, String password) {
        return null;
    }

    @Override
    public UserEntity getById(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User with id " + id + " not found"));
    }
}
