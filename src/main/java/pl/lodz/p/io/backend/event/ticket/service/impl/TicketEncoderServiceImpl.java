package pl.lodz.p.io.backend.event.ticket.service.impl;

import io.jsonwebtoken.Jwts;
import org.springframework.stereotype.Service;
import pl.lodz.p.io.backend.event.management.entity.EventEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermEntity;
import pl.lodz.p.io.backend.event.registration.entity.RegistrationEntity;
import pl.lodz.p.io.backend.event.ticket.configuration.TicketJwtProperties;
import pl.lodz.p.io.backend.event.ticket.entity.TicketEntity;
import pl.lodz.p.io.backend.event.ticket.service.TicketEncoderService;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;

import java.security.KeyPair;
import java.security.PrivateKey;
import java.time.Instant;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class TicketEncoderServiceImpl implements TicketEncoderService {

    private final String issuer;
    private final PrivateKey privateKey;

    public TicketEncoderServiceImpl(TicketJwtProperties ticketJwtProperties, KeyPair ticketJwtKeyPair) {
        this.issuer = ticketJwtProperties.getIssuer();
        this.privateKey = ticketJwtKeyPair.getPrivate();
    }

    @Override
    public String encodeJWT(TicketEntity ticket) {
        return Jwts.builder()
                .subject(ticket.getId().toString())
                .issuer(issuer)
                .issuedAt(Date.from(Instant.now()))
                .claims(buildClaims(ticket))
                .signWith(privateKey, Jwts.SIG.EdDSA)
                .compact();
    }

    private Map<String, Object> buildClaims(TicketEntity ticket) {
        RegistrationEntity registration = ticket.getRegistration();
        EventTermEntity eventTerm = registration.getEventTerm();
        EventEntity event = eventTerm.getEvent();
        UserEntity participant = registration.getParticipant();

        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("ticketType", ticket.getTypeName());
        claims.put("allowedEntries", ticket.getAllowedEntries());
        claims.put("usedEntries", ticket.getUsedEntries());
        claims.put("eventName", event.getName());
        claims.put("eventTermName", eventTerm.getName());
        claims.put("eventLocation", eventTerm.getLocation());
        claims.put("eventStart", eventTerm.getStart().toString());
        claims.put("eventEnd", eventTerm.getEnd().toString());
        claims.put("participantFirstName", participant.getFirstName());
        claims.put("participantLastName", participant.getLastName());
        claims.put("participantEmail", participant.getEmail());
        return claims;
    }

}
