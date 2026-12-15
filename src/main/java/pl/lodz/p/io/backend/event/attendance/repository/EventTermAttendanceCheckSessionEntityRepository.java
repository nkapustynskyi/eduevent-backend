package pl.lodz.p.io.backend.event.attendance.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import pl.lodz.p.io.backend.event.attendance.entity.EventTermAttendanceCheckSessionEntity;

import java.util.UUID;

@Service
public interface EventTermAttendanceCheckSessionEntityRepository extends JpaRepository<EventTermAttendanceCheckSessionEntity, UUID> {
}
