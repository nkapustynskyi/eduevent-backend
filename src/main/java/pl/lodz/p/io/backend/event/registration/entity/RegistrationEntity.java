package pl.lodz.p.io.backend.event.registration.entity;

import jakarta.persistence.*;
import lombok.*;
import pl.lodz.p.io.backend.common.AbstractEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermEntity;
import pl.lodz.p.io.backend.event.registration.model.RegistrationStatus;
import pl.lodz.p.io.backend.event.ticket.entity.TicketEntity;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Table(name = "registration")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RegistrationEntity extends AbstractEntity {

    @ManyToOne(optional = false)
    private EventTermEntity eventTerm;

    @ManyToOne(optional = false)
    private UserEntity participant;

    @Enumerated(EnumType.STRING)
    @Column(name = "registration_status", nullable = false)
    private RegistrationStatus registrationStatus;

    @OneToOne
    private TicketEntity ticket;

    @Column(name = "reserved_at", updatable = false)
    private LocalDateTime reservedAt;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Builder
    public RegistrationEntity(UUID id, Instant createdAt, Instant updatedAt, EventTermEntity eventTerm, UserEntity participant, RegistrationStatus registrationStatus, TicketEntity ticket, LocalDateTime reservedAt, LocalDateTime paidAt) {
        super(id, createdAt, updatedAt);
        this.eventTerm = eventTerm;
        this.participant = participant;
        this.registrationStatus = registrationStatus;
        this.ticket = ticket;
        this.reservedAt = reservedAt;
        this.paidAt = paidAt;
    }
}
