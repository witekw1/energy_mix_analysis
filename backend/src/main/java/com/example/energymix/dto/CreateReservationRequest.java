package com.example.energymix.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CreateReservationRequest(
        @NotNull UUID chargerId,
        @NotNull @Future OffsetDateTime startTime,
        @Min(1) @Max(6) int durationHours
) {
}
