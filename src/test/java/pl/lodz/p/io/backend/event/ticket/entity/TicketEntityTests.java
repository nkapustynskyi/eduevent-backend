package pl.lodz.p.io.backend.event.ticket.entity;

import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import pl.lodz.p.io.backend.BaseIntegrationTests;
import pl.lodz.p.io.backend.event.ticket.repository.TicketEntityRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TicketEntityTests extends BaseIntegrationTests {

    @Autowired
    private TicketEntityRepository ticketRepository;

    private TicketEntity givenTicket(Integer allowedEntries, int usedEntries) {
        return TicketEntity.builder()
                .allowedEntries(allowedEntries)
                .usedEntries(usedEntries)
                .typeName("Normal")
                .price(49.99f)
                .build();
    }

    @Test
    void acceptsUsedEntriesEqualToAllowedEntries() {
        TicketEntity ticket = givenTicket(2, 2);

        ticketRepository.saveAndFlush(ticket);

        assertNotNull(ticket.getId());
    }

    @Test
    void acceptsUnlimitedEntries() {
        TicketEntity ticket = givenTicket(null, 5);

        ticketRepository.saveAndFlush(ticket);

        assertNotNull(ticket.getId());
    }

    @Test
    void rejectsUsedEntriesAboveAllowedEntries() {
        TicketEntity ticket = givenTicket(1, 2);

        assertThrows(DataAccessException.class, () -> ticketRepository.saveAndFlush(ticket));
    }

    @Test
    void rejectsNegativeUsedEntries() {
        TicketEntity ticket = givenTicket(null, -1);

        assertThrows(ConstraintViolationException.class, () -> ticketRepository.saveAndFlush(ticket));
    }

    @Test
    void rejectsNonPositiveAllowedEntries() {
        TicketEntity ticket = givenTicket(0, 0);

        assertThrows(ConstraintViolationException.class, () -> ticketRepository.saveAndFlush(ticket));
    }

    @Test
    void getAvailableEntriesReturnsRemainingEntries() {
        TicketEntity ticket = givenTicket(5, 2);

        Integer availableEntries = ticket.getAvailableEntries();

        assertEquals(Integer.valueOf(3), availableEntries);
    }

    @Test
    void getAvailableEntriesReturnsNullForUnlimitedEntries() {
        TicketEntity ticket = givenTicket(null, 7);

        Integer availableEntries = ticket.getAvailableEntries();

        assertNull(availableEntries);
    }

    @Test
    void getAvailableEntriesReturnsZeroWhenUsedEntriesExceedAllowed() {
        TicketEntity ticket = givenTicket(1, 3);

        Integer availableEntries = ticket.getAvailableEntries();

        assertEquals(Integer.valueOf(0), availableEntries);
    }

}
