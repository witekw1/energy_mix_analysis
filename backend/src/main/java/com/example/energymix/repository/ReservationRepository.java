package com.example.energymix.repository;

import com.example.energymix.entity.Reservation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReservationRepository extends JpaRepository<Reservation, UUID> {
    @EntityGraph(attributePaths = "charger")
    List<Reservation> findAllByOwnerIdOrderByStartTimeAsc(UUID ownerId);

    Optional<Reservation> findByIdAndOwnerId(UUID id, UUID ownerId);

    boolean existsByCharger_IdAndStartTimeLessThanAndEndTimeGreaterThan(
            UUID chargerId,
            OffsetDateTime requestedEnd,
            OffsetDateTime requestedStart
    );
}
