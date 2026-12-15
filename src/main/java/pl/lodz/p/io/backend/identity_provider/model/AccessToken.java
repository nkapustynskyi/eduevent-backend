package pl.lodz.p.io.backend.identity_provider.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccessToken {
    private String accessToken;
    private UUID userId;
    private String refreshToken;
    private LocalDateTime expiryDate;
}
