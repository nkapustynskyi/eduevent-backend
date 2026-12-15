package pl.lodz.p.io.backend.common;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@MappedSuperclass
@Getter
@NoArgsConstructor
public abstract class VersionedEntity extends AbstractEntity {

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected VersionedEntity(UUID id, Instant createdAt, Instant updatedAt, Long version) {
        super(id, createdAt, updatedAt);
        this.version = version;
    }

}
