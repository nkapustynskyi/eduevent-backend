package pl.lodz.p.io.backend.identity_provider.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.identity_provider.model.AccessToken;
import pl.lodz.p.io.backend.identity_provider.repository.PasswordResetTokenEntityRepository;
import pl.lodz.p.io.backend.identity_provider.repository.RefreshTokenEntityRepository;
import pl.lodz.p.io.backend.identity_provider.repository.UserEntityRepository;
import pl.lodz.p.io.backend.identity_provider.service.AuthenticationProvider;
import pl.lodz.p.io.backend.notification.service.EmailService;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthenticationProviderImpl implements AuthenticationProvider {
    private final PasswordResetTokenEntityRepository passwordResetTokenRepository;
    private final RefreshTokenEntityRepository refreshTokenRepository;
    private final UserEntityRepository userRepository;
    private final EmailService emailService;

    @Override
    public AccessToken login(String email, String password) {
        return null;
    }

    public AccessToken generateAccessToken(UserEntity user) {
        return null;
    }

    public boolean validateToken(AccessToken token) {
        return false;
    }

    public UUID extractUserId(String token) {
        return null;
    }

    @Override
    public AccessToken refresh(String refreshToken) {
        return null;
    }

    @Override
    public void sendPasswordResetEmail(String email) {

    }

    @Override
    public void resetPassword(String passwordResetToken, String newPassword) {

    }

    @Override
    public void logout(String refreshToken) {

    }

    @Override
    public void logoutFromEverywhere(UUID userId) {

    }
}
