package com.example.energymix.dto;

import com.example.energymix.entity.Reservation;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ReservationResponse(
        UUID id,
        UUID chargerId,
        String chargerName,
        String chargerLocation,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        OffsetDateTime createdAt
) {
    public static ReservationResponse from(Reservation reservation) {
        return new ReservationResponse(
                reservation.getId(),
                reservation.getCharger().getId(),
                reservation.getCharger().getName(),
                reservation.getCharger().getLocation(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getCreatedAt()
        );
    }
}
