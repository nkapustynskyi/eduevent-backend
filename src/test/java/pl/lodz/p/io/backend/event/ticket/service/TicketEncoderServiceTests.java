package pl.lodz.p.io.backend.event.ticket.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pl.lodz.p.io.backend.BaseIntegrationTests;
import pl.lodz.p.io.backend.event.management.entity.EventEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermEntity;
import pl.lodz.p.io.backend.event.registration.entity.RegistrationEntity;
import pl.lodz.p.io.backend.event.registration.model.RegistrationStatus;
import pl.lodz.p.io.backend.event.ticket.entity.TicketEntity;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TicketEncoderServiceTests extends BaseIntegrationTests {

    @Autowired
    private TicketEncoderService ticketEncoderService;

    @Autowired
    private PublicKey ticketJwtPublicKey;

    private TicketEntity givenTicket(UUID ticketId) {
        EventEntity event = EventEntity.builder()
                .name("EduEvent 2026")
                .build();

        EventTermEntity eventTerm = EventTermEntity.builder()
                .name("Day 1")
                .location("Łódź")
                .start(LocalDateTime.of(2026, 12, 10, 9, 0))
                .end(LocalDateTime.of(2026, 12, 10, 18, 0))
                .seatLimit(100)
                .event(event)
                .build();

        UserEntity participant = UserEntity.builder()
                .firstName("Jan")
                .lastName("Kowalski")
                .email("jan.kowalski@example.com")
                .build();

        RegistrationEntity registration = RegistrationEntity.builder()
                .eventTerm(eventTerm)
                .registrationStatus(RegistrationStatus.PAID)
                .participant(participant)
                .build();

        return TicketEntity.builder()
                .id(ticketId)
                .registration(registration)
                .allowedEntries(2)
                .usedEntries(0)
                .typeName("Normal")
                .price(49.99f)
                .build();
    }

    @Test
    void signsTicketWithConfiguredKey() {
        UUID ticketId = UUID.randomUUID();
        String token = ticketEncoderService.encodeJWT(givenTicket(ticketId));

        Jws<Claims> jws = whenParsed(token, ticketJwtPublicKey);

        assertEquals("EdDSA", jws.getHeader().getAlgorithm());
        assertEquals(ticketId.toString(), jws.getPayload().getSubject());
    }

    @Test
    void payloadContainsTicketData() {
        UUID ticketId = UUID.randomUUID();
        String token = ticketEncoderService.encodeJWT(givenTicket(ticketId));

        Claims payload = whenParsed(token, ticketJwtPublicKey).getPayload();

        assertEquals(ticketId.toString(), payload.getSubject());
        assertEquals("eduevent", payload.getIssuer());
        assertEquals("Normal", payload.get("ticketType", String.class));
        assertEquals(Integer.valueOf(2), payload.get("allowedEntries", Integer.class));
        assertEquals(Integer.valueOf(0), payload.get("usedEntries", Integer.class));
        assertNull(payload.getExpiration());
    }

    @Test
    void payloadContainsEventData() {
        String token = ticketEncoderService.encodeJWT(givenTicket(UUID.randomUUID()));

        Claims payload = whenParsed(token, ticketJwtPublicKey).getPayload();

        assertEquals("EduEvent 2026", payload.get("eventName", String.class));
        assertEquals("Day 1", payload.get("eventTermName", String.class));
        assertEquals("Łódź", payload.get("eventLocation", String.class));
        assertEquals("2026-12-10T09:00", payload.get("eventStart", String.class));
        assertEquals("2026-12-10T18:00", payload.get("eventEnd", String.class));
    }

    @Test
    void payloadContainsParticipantData() {
        String token = ticketEncoderService.encodeJWT(givenTicket(UUID.randomUUID()));

        Claims payload = whenParsed(token, ticketJwtPublicKey).getPayload();

        assertEquals("Jan", payload.get("participantFirstName", String.class));
        assertEquals("Kowalski", payload.get("participantLastName", String.class));
        assertEquals("jan.kowalski@example.com", payload.get("participantEmail", String.class));
    }

    @Test
    void payloadMarksUnlimitedEntries() {
        TicketEntity ticket = givenTicket(UUID.randomUUID());
        ticket.setAllowedEntries(null);

        Claims payload = whenParsed(ticketEncoderService.encodeJWT(ticket), ticketJwtPublicKey).getPayload();

        assertFalse(payload.containsKey("allowedEntries"));
        assertNull(payload.get("allowedEntries"));
    }

    @Test
    void tokenIsNotVerifiableWithAnotherKey() {
        String token = ticketEncoderService.encodeJWT(givenTicket(UUID.randomUUID()));

        assertThrows(SignatureException.class, () -> whenParsed(token, generateKeyPair().getPublic()));
    }

    private Jws<Claims> whenParsed(String token, PublicKey publicKey) {
        return Jwts.parser()
                .verifyWith(publicKey)
                .build()
                .parseSignedClaims(token);
    }

    private static KeyPair generateKeyPair() {
        try {
            return KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

}
