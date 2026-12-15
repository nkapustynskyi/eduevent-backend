package pl.lodz.p.io.backend.event.ticket.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Configuration
public class TicketJwtConfiguration {

    private static final String TICKET_JWT_KEY_ALGORITHM = "Ed25519";
    private static final byte[] KEY_PAIR_PROBE = "ticket-jwt-key-pair-check".getBytes(StandardCharsets.US_ASCII);

    @Bean
    public KeyPair ticketJwtKeyPair(TicketJwtProperties properties) {
        Resource privateKeyResource = properties.getPrivateKey();
        Resource publicKeyResource = properties.getPublicKey();
        PrivateKey privateKey = readPrivateKey(privateKeyResource);
        PublicKey publicKey = readPublicKey(publicKeyResource);
        KeyPair keyPair = new KeyPair(publicKey, privateKey);
        verifyKeyPair(keyPair);
        return keyPair;
    }

    private static PrivateKey readPrivateKey(Resource resource) {
        if (!resource.exists()) {
            throw new IllegalStateException(String.format("Ticket JWT private key not found at: %s.", resource));
        }
        try {
            return KeyFactory.getInstance(TICKET_JWT_KEY_ALGORITHM)
                    .generatePrivate(new PKCS8EncodedKeySpec(decodePem(resource)));
        } catch (IOException exception) {
            throw new IllegalStateException(String.format("Cannot read ticket JWT private key from %s.", resource), exception);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException | IllegalArgumentException exception) {
            throw new IllegalStateException(String.format("Cannot parse ticket JWT private key from %s.", resource), exception);
        }
    }

    private static PublicKey readPublicKey(Resource resource) {
        if (!resource.exists()) {
            throw new IllegalStateException(String.format("Ticket JWT public key not found at: %s.", resource));
        }
        try {
            return KeyFactory.getInstance(TICKET_JWT_KEY_ALGORITHM)
                    .generatePublic(new X509EncodedKeySpec(decodePem(resource)));
        } catch (IOException exception) {
            throw new IllegalStateException(String.format("Cannot read ticket JWT public key from %s.", resource), exception);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException | IllegalArgumentException exception) {
            throw new IllegalStateException(String.format("Cannot parse ticket JWT public key from %s.", resource), exception);
        }
    }

    private static byte[] decodePem(Resource resource) throws IOException {
        try (InputStream inputStream = resource.getInputStream()) {
            String pem = new String(inputStream.readAllBytes())
                    .replaceAll("-----(BEGIN|END) (PRIVATE|PUBLIC) KEY-----", "")
                    .replaceAll("\\s", "");
            return Base64.getDecoder().decode(pem);
        }
    }

    private static void verifyKeyPair(KeyPair keyPair) {
        try {
            Signature signer = Signature.getInstance(TICKET_JWT_KEY_ALGORITHM);
            signer.initSign(keyPair.getPrivate());
            signer.update(KEY_PAIR_PROBE);
            byte[] signature = signer.sign();

            Signature verifier = Signature.getInstance(TICKET_JWT_KEY_ALGORITHM);
            verifier.initVerify(keyPair.getPublic());
            verifier.update(KEY_PAIR_PROBE);
            if (!verifier.verify(signature)) {
                throw new IllegalStateException("Ticket JWT private and public keys do not match.");
            }
        } catch (NoSuchAlgorithmException | InvalidKeyException | SignatureException exception) {
            throw new IllegalStateException("Cannot verify ticket JWT key pair.", exception);
        }
    }

    @Bean
    public PublicKey ticketJwtPublicKey(KeyPair ticketJwtKeyPair) {
        return ticketJwtKeyPair.getPublic();
    }

}
