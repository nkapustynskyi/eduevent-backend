package pl.lodz.p.io.backend.event.ticket.service;

import pl.lodz.p.io.backend.event.ticket.entity.TicketEntity;

public interface TicketEncoderService {

    String encodeJWT(TicketEntity ticket);

}
