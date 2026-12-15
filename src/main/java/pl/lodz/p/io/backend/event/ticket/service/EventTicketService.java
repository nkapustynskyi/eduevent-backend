package pl.lodz.p.io.backend.event.ticket.service;

import pl.lodz.p.io.backend.event.registration.entity.RegistrationEntity;
import pl.lodz.p.io.backend.event.ticket.entity.TicketEntity;

import java.awt.image.BufferedImage;
import java.util.UUID;

public interface EventTicketService {

    TicketEntity generateTicket(RegistrationEntity registration, UUID ticketTypeId);

    TicketEntity generateTicket(RegistrationEntity registration, UUID ticketTypeId, Integer allowedEntries);

    BufferedImage generateTicketQR(TicketEntity ticket);

    TicketEntity getTicket(UUID ticketId);

    TicketEntity getTicketByRegistration(RegistrationEntity registration);

    boolean canParticipantEnter(UUID ticketId);

    void useParticipantEntry(UUID ticketId);

    boolean hasIssuedTicketsForType(UUID ticketTypeId);
}
