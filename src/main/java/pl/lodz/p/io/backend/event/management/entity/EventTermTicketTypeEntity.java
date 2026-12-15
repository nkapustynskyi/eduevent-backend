package pl.lodz.p.io.backend.event.management.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.*;
import pl.lodz.p.io.backend.common.AbstractEntity;

import java.time.Instant;
import java.util.UUID;

@Table(name = "ticket_type")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventTermTicketTypeEntity extends AbstractEntity {

    @ManyToOne(optional = false)
    private EventTermEntity eventTerm;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "price", nullable = false)
    private float price;

    @Column(name = "is_available", nullable = false)
    private boolean available;

    @Builder
    public EventTermTicketTypeEntity(
            UUID id,
            Instant createdAt,
            Instant updatedAt,
            EventTermEntity eventTerm,
            String name,
            float price,
            boolean available
    ) {
        super(id, createdAt, updatedAt);
        this.eventTerm = eventTerm;
        this.name = name;
        this.price = price;
        this.available = available;
    }
}
