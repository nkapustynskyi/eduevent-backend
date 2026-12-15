package pl.lodz.p.io.backend.identity_provider.service;

import pl.lodz.p.io.backend.identity_provider.model.AccessToken;

import java.util.UUID;

public interface AuthenticationProvider {
    AccessToken login(String email, String password);

    void sendPasswordResetEmail(String email);

    void resetPassword(String passwordResetToken, String newPassword);

    AccessToken refresh(String refreshToken);

    void logout(String refreshToken);

    void logoutFromEverywhere(UUID userId);
}
