package pl.lodz.p.io.backend.event.ticket.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import pl.lodz.p.io.backend.event.management.entity.EventEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermTicketTypeEntity;
import pl.lodz.p.io.backend.event.management.repository.EventTermTicketTypeEntityRepository;
import pl.lodz.p.io.backend.event.registration.entity.RegistrationEntity;
import pl.lodz.p.io.backend.event.registration.model.RegistrationStatus;
import pl.lodz.p.io.backend.event.registration.repository.RegistrationEntityRepository;
import pl.lodz.p.io.backend.event.ticket.entity.TicketEntity;
import pl.lodz.p.io.backend.event.ticket.exception.NoEntriesLeftException;
import pl.lodz.p.io.backend.event.ticket.exception.TicketModifiedConcurrentlyException;
import pl.lodz.p.io.backend.event.ticket.exception.TicketNotFoundException;
import pl.lodz.p.io.backend.event.ticket.exception.TicketNotUsableException;
import pl.lodz.p.io.backend.event.management.exception.TicketTypeNotFoundException;
import pl.lodz.p.io.backend.event.ticket.repository.TicketEntityRepository;
import pl.lodz.p.io.backend.event.ticket.service.impl.EventTicketServiceImpl;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventTicketServiceTests {

    @Mock
    private TicketEntityRepository ticketRepository;

    @Mock
    private RegistrationEntityRepository registrationRepository;

    @Mock
    private EventTermTicketTypeEntityRepository ticketTypeRepository;

    @InjectMocks
    private EventTicketServiceImpl service;

    private RegistrationEntity givenRegistration(RegistrationStatus status, LocalDateTime termEnd) {
        EventEntity event = EventEntity.builder()
                .name("EduEvent 2026")
                .build();

        EventTermEntity eventTerm = EventTermEntity.builder()
                .name("Day 1")
                .location("Łódź")
                .start(termEnd.minusDays(1))
                .end(termEnd)
                .seatLimit(100)
                .event(event)
                .build();

        UserEntity participant = UserEntity.builder()
                .firstName("Jan")
                .lastName("Kowalski")
                .email("jan.kowalski@example.com")
                .build();

        return RegistrationEntity.builder()
                .id(UUID.randomUUID())
                .eventTerm(eventTerm)
                .registrationStatus(status)
                .participant(participant)
                .build();
    }

    private EventTermTicketTypeEntity givenTicketType() {
        return EventTermTicketTypeEntity.builder()
                .name("Normal")
                .price(49.99f)
                .available(true)
                .build();
    }

    private TicketEntity givenTicket(RegistrationEntity registration, Integer allowedEntries, int usedEntries) {
        return TicketEntity.builder()
                .id(UUID.randomUUID())
                .registration(registration)
                .allowedEntries(allowedEntries)
                .usedEntries(usedEntries)
                .typeName("Normal")
                .price(49.99f)
                .build();
    }

    @Test
    void generateTicketCreatesTicketWithDataFromType() {
        UUID ticketTypeId = UUID.randomUUID();
        EventTermTicketTypeEntity ticketType = givenTicketType();
        RegistrationEntity registration = givenRegistration(RegistrationStatus.PAID, LocalDateTime.now().plusDays(1));
        when(ticketTypeRepository.findById(ticketTypeId)).thenReturn(Optional.of(ticketType));
        when(ticketRepository.save(any(TicketEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TicketEntity ticket = service.generateTicket(registration, ticketTypeId, 5);

        assertSame(ticketType, ticket.getTicketType());
        assertEquals("Normal", ticket.getTypeName());
        assertEquals(49.99f, ticket.getPrice(), 0.001f);
        assertEquals(Integer.valueOf(5), ticket.getAllowedEntries());
        assertEquals(0, ticket.getUsedEntries());
    }

    @Test
    void generateTicketCreatesUnlimitedTicketWhenLimitNotSpecified() {
        UUID ticketTypeId = UUID.randomUUID();
        RegistrationEntity registration = givenRegistration(RegistrationStatus.PAID, LocalDateTime.now().plusDays(1));
        when(ticketTypeRepository.findById(ticketTypeId)).thenReturn(Optional.of(givenTicketType()));
        when(ticketRepository.save(any(TicketEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TicketEntity ticket = service.generateTicket(registration, ticketTypeId);

        assertNull(ticket.getAllowedEntries());
    }

    @Test
    void generateTicketSetsAndSavesRegistrationTicket() {
        UUID ticketTypeId = UUID.randomUUID();
        RegistrationEntity registration = givenRegistration(RegistrationStatus.PAID, LocalDateTime.now().plusDays(1));
        when(ticketTypeRepository.findById(ticketTypeId)).thenReturn(Optional.of(givenTicketType()));
        when(ticketRepository.save(any(TicketEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TicketEntity ticket = service.generateTicket(registration, ticketTypeId);

        assertSame(ticket, registration.getTicket());
        verify(registrationRepository).save(registration);
    }

    @Test
    void generateTicketIsIdempotent() {
        RegistrationEntity registration = givenRegistration(RegistrationStatus.PAID, LocalDateTime.now().plusDays(1));
        TicketEntity existing = givenTicket(registration, 1, 0);
        registration.setTicket(existing);

        TicketEntity result = service.generateTicket(registration, UUID.randomUUID());

        assertSame(existing, result);
        verifyNoInteractions(ticketRepository, ticketTypeRepository, registrationRepository);
    }

    @Test
    void generateTicketRejectsUnpaidRegistration() {
        RegistrationEntity registration = givenRegistration(
                RegistrationStatus.TEMPORARILY_RESERVED, LocalDateTime.now().plusDays(1));

        assertThrows(TicketNotUsableException.class, () -> service.generateTicket(registration, UUID.randomUUID()));
    }

    @Test
    void generateTicketThrowsWhenTicketTypeDoesNotExist() {
        UUID ticketTypeId = UUID.randomUUID();
        RegistrationEntity registration = givenRegistration(RegistrationStatus.PAID, LocalDateTime.now().plusDays(1));
        when(ticketTypeRepository.findById(ticketTypeId)).thenReturn(Optional.empty());

        assertThrows(TicketTypeNotFoundException.class, () -> service.generateTicket(registration, ticketTypeId));
    }

    @Test
    void getTicketReturnsTicket() {
        TicketEntity ticket = givenTicket(givenRegistration(RegistrationStatus.PAID, LocalDateTime.now().plusDays(1)),
                1, 0);
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));

        TicketEntity result = service.getTicket(ticket.getId());

        assertSame(ticket, result);
    }

    @Test
    void getTicketByRegistrationReturnsTicket() {
        RegistrationEntity registration = givenRegistration(RegistrationStatus.PAID, LocalDateTime.now().plusDays(1));
        TicketEntity ticket = givenTicket(registration, 1, 0);
        registration.setTicket(ticket);

        TicketEntity result = service.getTicketByRegistration(registration);

        assertSame(ticket, result);
    }

    @Test
    void getTicketByRegistrationThrowsWhenTicketIsMissing() {
        RegistrationEntity registration = givenRegistration(RegistrationStatus.PAID, LocalDateTime.now().plusDays(1));

        assertThrows(TicketNotFoundException.class, () -> service.getTicketByRegistration(registration));
    }

    @Test
    void canParticipantAllowsEntryWhenHasEntriesLeftAndPaidAndOngoingTerm() {
        TicketEntity ticket = givenTicket(givenRegistration(RegistrationStatus.PAID, LocalDateTime.now().plusDays(1)),
                2, 1);
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));

        boolean canEnter = service.canParticipantEnter(ticket.getId());

        assertTrue(canEnter);
    }

    @Test
    void canParticipantRejectsEntryWhenNoEntriesLeft() {
        TicketEntity ticket = givenTicket(givenRegistration(RegistrationStatus.PAID, LocalDateTime.now().plusDays(1)),
                1, 1);
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));

        boolean canEnter = service.canParticipantEnter(ticket.getId());

        assertFalse(canEnter);
    }

    @Test
    void canParticipantEnterThrowsWhenTicketDoesNotExist() {
        UUID ticketId = UUID.randomUUID();
        when(ticketRepository.findById(ticketId)).thenReturn(Optional.empty());

        assertThrows(TicketNotFoundException.class, () -> service.canParticipantEnter(ticketId));
    }

    @Test
    void canParticipantRejectsEntryWhenRegistrationIsNotPaid() {
        TicketEntity ticket = givenTicket(
                givenRegistration(RegistrationStatus.TEMPORARILY_RESERVED, LocalDateTime.now().plusDays(1)),
                1, 0);
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));

        boolean canEnter = service.canParticipantEnter(ticket.getId());

        assertFalse(canEnter);
    }

    @Test
    void canParticipantRejectsEntryWhenEventTermHasEnded() {
        TicketEntity ticket = givenTicket(givenRegistration(RegistrationStatus.PAID, LocalDateTime.now().minusDays(1)),
                1, 0);
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));

        boolean canEnter = service.canParticipantEnter(ticket.getId());

        assertFalse(canEnter);
    }

    @Test
    void useParticipantEntryIncrementsUsedEntries() {
        TicketEntity ticket = givenTicket(givenRegistration(RegistrationStatus.PAID, LocalDateTime.now().plusDays(1)),
                2, 0);
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));

        service.useParticipantEntry(ticket.getId());

        assertEquals(1, ticket.getUsedEntries());
    }

    @Test
    void useParticipantEntryThrowsWhenTicketDoesNotExist() {
        UUID ticketId = UUID.randomUUID();
        when(ticketRepository.findById(ticketId)).thenReturn(Optional.empty());

        assertThrows(TicketNotFoundException.class, () -> service.useParticipantEntry(ticketId));
    }

    @Test
    void useParticipantEntryThrowsWhenNoEntriesLeft() {
        TicketEntity ticket = givenTicket(givenRegistration(RegistrationStatus.PAID, LocalDateTime.now().plusDays(1)),
                1, 1);
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));

        assertThrows(NoEntriesLeftException.class, () -> service.useParticipantEntry(ticket.getId()));
    }

    @Test
    void useParticipantEntryThrowsWhenRegistrationIsNotPaid() {
        TicketEntity ticket = givenTicket(
                givenRegistration(RegistrationStatus.TEMPORARILY_RESERVED, LocalDateTime.now().plusDays(1)),
                2, 0);
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));

        assertThrows(TicketNotUsableException.class, () -> service.useParticipantEntry(ticket.getId()));
    }

    @Test
    void useParticipantEntryThrowsWhenTicketWasModifiedConcurrently() {
        TicketEntity ticket = givenTicket(givenRegistration(RegistrationStatus.PAID, LocalDateTime.now().plusDays(1)),
                2, 0);
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));
        doThrow(new ObjectOptimisticLockingFailureException(TicketEntity.class, ticket.getId()))
                .when(ticketRepository).flush();

        assertThrows(TicketModifiedConcurrentlyException.class, () -> service.useParticipantEntry(ticket.getId()));
    }

    @Test
    void useParticipantEntryThrowsWhenEventTermHasEnded() {
        TicketEntity ticket = givenTicket(givenRegistration(RegistrationStatus.PAID, LocalDateTime.now().minusDays(1)),
                1, 0);
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));

        assertThrows(TicketNotUsableException.class, () -> service.useParticipantEntry(ticket.getId()));
    }

    @Test
    void hasIssuedTicketsForTypeReturnsTrueWhenThereAreIssuedTickets() {
        UUID ticketTypeId = UUID.randomUUID();
        when(ticketRepository.existsByTicketTypeId(ticketTypeId)).thenReturn(true);

        boolean result = service.hasIssuedTicketsForType(ticketTypeId);

        assertTrue(result);
    }

    @Test
    void hasIssuedTicketsForTypeReturnsFalseWhenNoIssuedTickets() {
        UUID ticketTypeId = UUID.randomUUID();
        when(ticketRepository.existsByTicketTypeId(ticketTypeId)).thenReturn(false);

        boolean result = service.hasIssuedTicketsForType(ticketTypeId);

        assertFalse(result);
    }

}
