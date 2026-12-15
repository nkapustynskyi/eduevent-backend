package pl.lodz.p.io.backend.event.ticket.service;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.LuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pl.lodz.p.io.backend.BaseIntegrationTests;
import pl.lodz.p.io.backend.event.management.entity.EventEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermEntity;
import pl.lodz.p.io.backend.event.registration.entity.RegistrationEntity;
import pl.lodz.p.io.backend.event.registration.model.RegistrationStatus;
import pl.lodz.p.io.backend.event.ticket.entity.TicketEntity;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;

import java.awt.image.BufferedImage;
import java.security.PublicKey;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EventTicketServiceQrTests extends BaseIntegrationTests {

    @Autowired
    private EventTicketService eventTicketService;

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
    void generatesQrCodeContainingSignedTicketToken() throws Exception {
        UUID ticketId = UUID.randomUUID();

        BufferedImage image = eventTicketService.generateTicketQR(givenTicket(ticketId));

        String token = decode(image);
        Claims payload = Jwts.parser()
                .verifyWith(ticketJwtPublicKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        assertEquals(ticketId.toString(), payload.getSubject());
    }

    private static String decode(BufferedImage image) throws Exception {
        LuminanceSource source = new BufferedImageLuminanceSource(image);
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));
        Result result = new QRCodeReader().decode(bitmap);
        return result.getText();
    }

}
