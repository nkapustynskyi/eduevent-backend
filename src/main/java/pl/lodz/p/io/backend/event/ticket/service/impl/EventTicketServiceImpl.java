package pl.lodz.p.io.backend.event.ticket.service.impl;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.lodz.p.io.backend.event.management.entity.EventTermTicketTypeEntity;
import pl.lodz.p.io.backend.event.management.exception.TicketTypeNotFoundException;
import pl.lodz.p.io.backend.event.management.repository.EventTermTicketTypeEntityRepository;
import pl.lodz.p.io.backend.event.registration.entity.RegistrationEntity;
import pl.lodz.p.io.backend.event.registration.model.RegistrationStatus;
import pl.lodz.p.io.backend.event.registration.repository.RegistrationEntityRepository;
import pl.lodz.p.io.backend.event.ticket.entity.TicketEntity;
import pl.lodz.p.io.backend.event.ticket.exception.NoEntriesLeftException;
import pl.lodz.p.io.backend.event.ticket.exception.TicketModifiedConcurrentlyException;
import pl.lodz.p.io.backend.event.ticket.exception.TicketNotFoundException;
import pl.lodz.p.io.backend.event.ticket.exception.TicketNotUsableException;
import pl.lodz.p.io.backend.event.ticket.repository.TicketEntityRepository;
import pl.lodz.p.io.backend.event.ticket.service.EventTicketService;
import pl.lodz.p.io.backend.event.ticket.service.TicketEncoderService;

import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EventTicketServiceImpl implements EventTicketService {

    private static final Integer UNLIMITED_ENTRIES = null;
    private static final int QR_CODE_SIZE = 300;

    private final TicketEntityRepository ticketRepository;
    private final RegistrationEntityRepository registrationRepository;
    private final EventTermTicketTypeEntityRepository ticketTypeRepository;
    private final TicketEncoderService ticketEncoderService;

    @Override
    @Transactional
    public TicketEntity generateTicket(RegistrationEntity registration, UUID ticketTypeId) {
        return generateTicket(registration, ticketTypeId, UNLIMITED_ENTRIES);
    }

    @Override
    @Transactional
    public TicketEntity generateTicket(RegistrationEntity registration, UUID ticketTypeId, Integer allowedEntries) {
        if (registration.getTicket() != null) {
            return registration.getTicket();
        }
        if (registration.getRegistrationStatus() != RegistrationStatus.PAID) {
            throw TicketNotUsableException.forUnpaidRegistration();
        }

        EventTermTicketTypeEntity ticketType = ticketTypeRepository.findById(ticketTypeId)
                .orElseThrow(() -> new TicketTypeNotFoundException(ticketTypeId));

        TicketEntity ticket = TicketEntity.builder()
                .registration(registration)
                .ticketType(ticketType)
                .allowedEntries(allowedEntries)
                .usedEntries(0)
                .typeName(ticketType.getName())
                .price(ticketType.getPrice())
                .build();

        TicketEntity savedTicket = ticketRepository.save(ticket);
        registration.setTicket(savedTicket);
        registrationRepository.save(registration);
        return savedTicket;
    }

    @Override
    public BufferedImage generateTicketQR(TicketEntity ticket) {
        String token = ticketEncoderService.encodeJWT(ticket);
        try {
            BitMatrix matrix = new QRCodeWriter().encode(token, BarcodeFormat.QR_CODE, QR_CODE_SIZE, QR_CODE_SIZE);
            return MatrixToImageWriter.toBufferedImage(matrix);
        } catch (WriterException exception) {
            throw new IllegalStateException("Cannot generate ticket QR code.", exception);
        }
    }

    @Override
    public TicketEntity getTicket(UUID ticketId) {
        return findTicket(ticketId);
    }

    @Override
    public TicketEntity getTicketByRegistration(RegistrationEntity registration) {
        if (registration.getTicket() == null) {
            throw TicketNotFoundException.forRegistration(registration.getId());
        }
        return registration.getTicket();
    }

    @Override
    public boolean canParticipantEnter(UUID ticketId) {
        TicketEntity ticket = findTicket(ticketId);
        return hasEntriesLeft(ticket) && isUsable(ticket);
    }

    @Override
    @Transactional
    public void useParticipantEntry(UUID ticketId) {
        TicketEntity ticket = findTicket(ticketId);
        if (!hasEntriesLeft(ticket)) {
            throw new NoEntriesLeftException(ticketId);
        }
        if (!isUsable(ticket)) {
            throw new TicketNotUsableException(ticketId);
        }
        ticket.setUsedEntries(ticket.getUsedEntries() + 1);
        try {
            ticketRepository.flush();
        } catch (OptimisticLockingFailureException exception) {
            throw new TicketModifiedConcurrentlyException(ticketId);
        }
    }

    private TicketEntity findTicket(UUID ticketId) {
        return ticketRepository.findById(ticketId)
                .orElseThrow(() -> new TicketNotFoundException(ticketId));
    }

    private boolean hasEntriesLeft(TicketEntity ticket) {
        Integer availableEntries = ticket.getAvailableEntries();
        return availableEntries == null || availableEntries > 0;
    }

    private boolean isUsable(TicketEntity ticket) {
        RegistrationEntity registration = ticket.getRegistration();
        return registration.getRegistrationStatus() == RegistrationStatus.PAID
                && registration.getEventTerm().getEnd().isAfter(LocalDateTime.now());
    }

    @Override
    public boolean hasIssuedTicketsForType(UUID ticketTypeId) {
        return ticketRepository.existsByTicketTypeId(ticketTypeId);
    }

}
