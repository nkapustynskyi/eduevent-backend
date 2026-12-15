package pl.lodz.p.io.backend.event.ticket.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import lombok.*;
import pl.lodz.p.io.backend.common.VersionedEntity;
import pl.lodz.p.io.backend.event.attendance.entity.TicketCheckEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTermTicketTypeEntity;
import pl.lodz.p.io.backend.event.registration.entity.RegistrationEntity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Table(
        name = "ticket",
        check = @CheckConstraint(
                name = "ck_ticket_entries",
                constraint = "allowed_entries IS NULL OR used_entries <= allowed_entries"
        )
)
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TicketEntity extends VersionedEntity {

    @OneToOne(mappedBy = "ticket", optional = false)
    private RegistrationEntity registration;

    @OneToMany(mappedBy = "ticket")
    private List<TicketCheckEntity> ticketChecks;

    @ManyToOne
    private EventTermTicketTypeEntity ticketType;

    @Column(name = "allowed_entries")
    @Min(1)
    private Integer allowedEntries;

    @Column(name = "used_entries", nullable = false)
    @Min(0)
    private int usedEntries;

    @Column(name = "type_name", nullable = false)
    private String typeName;

    @Column(name = "price", nullable = false, precision = 2)
    @Min(0)
    private float price;

    public boolean hasUnlimitedEntries() {
        return allowedEntries == null;
    }

    public Integer getAvailableEntries() {
        return hasUnlimitedEntries() ? null : Math.max(0, allowedEntries - usedEntries);
    }

    @Builder
    public TicketEntity(UUID id, Instant createdAt, Instant updatedAt, RegistrationEntity registration,
                        List<TicketCheckEntity> ticketChecks, EventTermTicketTypeEntity ticketType,
                        Integer allowedEntries, int usedEntries, String typeName, float price) {
        super(id, createdAt, updatedAt, null);
        this.registration = registration;
        this.ticketChecks = ticketChecks;
        this.ticketType = ticketType;
        this.allowedEntries = allowedEntries;
        this.usedEntries = usedEntries;
        this.typeName = typeName;
        this.price = price;
    }
}
