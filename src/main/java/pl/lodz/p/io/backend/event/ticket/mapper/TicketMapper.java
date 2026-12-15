package pl.lodz.p.io.backend.event.ticket.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import pl.lodz.p.io.backend.event.ticket.dto.response.TicketResponse;
import pl.lodz.p.io.backend.event.ticket.entity.TicketEntity;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface TicketMapper {

    @Mapping(target = "eventName", source = "registration.eventTerm.event.name")
    @Mapping(target = "eventTermName", source = "registration.eventTerm.name")
    @Mapping(target = "eventLocation", source = "registration.eventTerm.location")
    @Mapping(target = "eventStart", source = "registration.eventTerm.start")
    @Mapping(target = "eventEnd", source = "registration.eventTerm.end")
    @Mapping(target = "participantFirstName", source = "registration.participant.firstName")
    @Mapping(target = "participantLastName", source = "registration.participant.lastName")
    @Mapping(target = "participantEmail", source = "registration.participant.email")
    TicketResponse toResponse(TicketEntity ticket);

}
