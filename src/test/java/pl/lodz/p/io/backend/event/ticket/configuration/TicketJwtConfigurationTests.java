package pl.lodz.p.io.backend.event.ticket.configuration;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class TicketJwtConfigurationTests {

    private static final Resource TEST_PRIVATE_KEY = new ClassPathResource("ticket-jwt-test-private.pem");
    private static final Resource TEST_PUBLIC_KEY = new ClassPathResource("ticket-jwt-test-public.pem");

    private final TicketJwtConfiguration configuration = new TicketJwtConfiguration();

    private TicketJwtProperties givenProperties(Resource privateKey, Resource publicKey) {
        TicketJwtProperties properties = new TicketJwtProperties();
        properties.setPrivateKey(privateKey);
        properties.setPublicKey(publicKey);
        return properties;
    }

    private Resource givenPublicKeyResource() throws IOException {
        KeyPair keyPair = givenKeyPair();
        Path file = Files.createTempFile("ticket-jwt-public", ".pem");
        file.toFile().deleteOnExit();
        String pem = "-----BEGIN PUBLIC KEY-----\n"
                + Base64.getMimeEncoder(64, "\n".getBytes())
                .encodeToString(keyPair.getPublic().getEncoded())
                + "\n-----END PUBLIC KEY-----\n";
        Files.writeString(file, pem);
        return new FileSystemResource(file);
    }

    private static KeyPair givenKeyPair() {
        try {
            return KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    @Test
    void failsWhenPrivateKeyFileDoesNotExist() {
        Resource missingPrivateKey = new ClassPathResource("missing-private.pem");
        TicketJwtProperties properties = givenProperties(missingPrivateKey, TEST_PUBLIC_KEY);

        assertThrows(IllegalStateException.class, () -> configuration.ticketJwtKeyPair(properties));
    }

    @Test
    void failsWhenPublicKeyFileDoesNotExist() {
        Resource missingPublicKey = new ClassPathResource("missing-public.pem");
        TicketJwtProperties properties = givenProperties(TEST_PRIVATE_KEY, missingPublicKey);

        assertThrows(IllegalStateException.class, () -> configuration.ticketJwtKeyPair(properties));
    }

    @Test
    void failsWhenPrivateKeyFileIsNotAKey() {
        Resource nonKeyFile = new ClassPathResource("application.yaml");
        TicketJwtProperties properties = givenProperties(nonKeyFile, TEST_PUBLIC_KEY);

        assertThrows(IllegalStateException.class, () -> configuration.ticketJwtKeyPair(properties));
    }

    @Test
    void failsWhenPublicKeyFileIsNotAKey() {
        Resource nonKeyFile = new ClassPathResource("application.yaml");
        TicketJwtProperties properties = givenProperties(TEST_PRIVATE_KEY, nonKeyFile);

        assertThrows(IllegalStateException.class, () -> configuration.ticketJwtKeyPair(properties));
    }

    @Test
    void failsWhenKeyPairDoesNotMatch() throws IOException {
        TicketJwtProperties properties = givenProperties(TEST_PRIVATE_KEY, givenPublicKeyResource());

        assertThrows(IllegalStateException.class, () -> configuration.ticketJwtKeyPair(properties));
    }

    @Test
    void loadsEd25519KeyPair() {
        TicketJwtProperties properties = givenProperties(TEST_PRIVATE_KEY, TEST_PUBLIC_KEY);

        KeyPair keyPair = configuration.ticketJwtKeyPair(properties);

        assertEquals("EdDSA", keyPair.getPrivate().getAlgorithm());
        assertEquals("EdDSA", keyPair.getPublic().getAlgorithm());
    }

}
