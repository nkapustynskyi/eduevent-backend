package pl.lodz.p.io.backend.event.ticket.configuration;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@Configuration
@ConfigurationProperties(prefix = "pl.lodz.p.io.backend.ticket.jwt")
public class TicketJwtProperties {

    @NotBlank
    private String issuer;

    /**
     * PKCS#8 PEM file with the Ed25519 private key
     */
    @NotNull
    private Resource privateKey;

    /**
     * X.509 PEM file with the Ed25519 public key
     */
    @NotNull
    private Resource publicKey;

}
