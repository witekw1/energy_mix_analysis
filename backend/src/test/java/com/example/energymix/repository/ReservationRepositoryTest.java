package com.example.energymix.repository;

import com.example.energymix.entity.Charger;
import com.example.energymix.entity.Reservation;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ReservationRepositoryTest {
    @Autowired
    private ReservationRepository reservations;

    @Autowired
    private ChargerRepository chargers;

    @Test
    void overlapQueryOnlyMatchesOverlappingReservationsOnTheSameCharger() {
        Charger charger = chargers.save(new Charger("Test Charger", "London, UK"));
        Charger otherCharger = chargers.save(new Charger("Other Charger", "Bristol, UK"));
        UUID ownerId = UUID.randomUUID();
        OffsetDateTime existingStart = OffsetDateTime.parse("2027-01-01T10:00:00Z");
        OffsetDateTime existingEnd = existingStart.plusHours(2);
        reservations.save(new Reservation(charger, ownerId, existingStart, existingEnd));

        boolean overlaps = reservations.existsByCharger_IdAndStartTimeLessThanAndEndTimeGreaterThan(
                charger.getId(),
                existingStart.plusHours(3),
                existingStart.plusHours(1)
        );
        boolean backToBack = reservations.existsByCharger_IdAndStartTimeLessThanAndEndTimeGreaterThan(
                charger.getId(),
                existingEnd.plusHours(1),
                existingEnd
        );
        boolean sameTimeDifferentCharger = reservations.existsByCharger_IdAndStartTimeLessThanAndEndTimeGreaterThan(
                otherCharger.getId(),
                existingStart.plusHours(3),
                existingStart.plusHours(1)
        );

        assertThat(overlaps).isTrue();
        assertThat(backToBack).isFalse();
        assertThat(sameTimeDifferentCharger).isFalse();
    }
}
