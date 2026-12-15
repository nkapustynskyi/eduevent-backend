package pl.lodz.p.io.backend.event.ticket.rest;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.lodz.p.io.backend.event.ticket.dto.response.TicketEntryValidationResponse;
import pl.lodz.p.io.backend.event.ticket.dto.response.TicketResponse;
import pl.lodz.p.io.backend.event.ticket.entity.TicketEntity;
import pl.lodz.p.io.backend.event.ticket.mapper.TicketMapper;
import pl.lodz.p.io.backend.event.ticket.service.EventTicketService;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.PublicKey;
import java.util.Base64;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ticket")
@RequiredArgsConstructor
public class TicketController {

    private final EventTicketService eventTicketService;
    private final TicketMapper ticketMapper;
    private final PublicKey ticketJwtPublicKey;

    @GetMapping("/{ticketId}")
    public ResponseEntity<TicketResponse> getTicket(@PathVariable UUID ticketId) {
        return ResponseEntity.ok(ticketMapper.toResponse(eventTicketService.getTicket(ticketId)));
    }

    @GetMapping(value = "/{ticketId}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> getTicketQr(@PathVariable UUID ticketId) {
        TicketEntity ticket = eventTicketService.getTicket(ticketId);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(toPng(eventTicketService.generateTicketQR(ticket)));
    }

    private static byte[] toPng(BufferedImage image) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            ImageIO.write(image, "PNG", outputStream);
            return outputStream.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot encode ticket QR code to PNG.", exception);
        }
    }

    @GetMapping("/{ticketId}/entry")
    @Operation(summary = "Check whether the participant can enter using the ticket (does not consume an entry)")
    public ResponseEntity<TicketEntryValidationResponse> validateEntry(@PathVariable UUID ticketId) {
        return ResponseEntity.ok(new TicketEntryValidationResponse(eventTicketService.canParticipantEnter(ticketId)));
    }

    @PostMapping("/{ticketId}/entry")
    @Operation(summary = "Register the participant's entry using the ticket (consumes one entry)")
    public ResponseEntity<TicketResponse> useEntry(@PathVariable UUID ticketId) {
        eventTicketService.useParticipantEntry(ticketId);
        return ResponseEntity.ok(ticketMapper.toResponse(eventTicketService.getTicket(ticketId)));
    }

    @GetMapping("/public-key")
    public ResponseEntity<String> getPublicKey() {
        return ResponseEntity.ok(toPem(ticketJwtPublicKey));
    }

    private static String toPem(PublicKey publicKey) {
        String base64 = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(publicKey.getEncoded());
        return String.format("-----BEGIN PUBLIC KEY-----\n%s\n-----END PUBLIC KEY-----\n", base64);
    }

}
