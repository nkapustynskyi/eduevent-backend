package pl.lodz.p.io.backend.identity_provider.rest;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pl.lodz.p.io.backend.identity_provider.dto.LoginRequestDto;
import pl.lodz.p.io.backend.identity_provider.dto.RefreshTokenRequestDto;
import pl.lodz.p.io.backend.identity_provider.dto.ResetPasswordRequestDto;
import pl.lodz.p.io.backend.identity_provider.model.AccessToken;
import pl.lodz.p.io.backend.identity_provider.service.AuthenticationProvider;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthenticationController {
    private final AuthenticationProvider authenticationProvider;

    @PostMapping("/login")
    public ResponseEntity<AccessToken> login(@RequestBody LoginRequestDto body) {
        return null;
    }

    @PostMapping("/refresh")
    public ResponseEntity<AccessToken> refresh(@RequestBody RefreshTokenRequestDto body) {
        return null;
    }

    @PostMapping("/password-reset")
    public ResponseEntity<Void> sendPasswordResetEmail(@RequestParam String email) {
        return ResponseEntity.ok().build();
    }

    @PostMapping("/password-reset/confirm")
    public ResponseEntity<Void> resetPassword(@RequestBody ResetPasswordRequestDto body) {
        return ResponseEntity.ok().build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestBody RefreshTokenRequestDto body) {
        return ResponseEntity.ok().build();
    }
}
