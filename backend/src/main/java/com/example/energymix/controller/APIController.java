package com.example.energymix.controller;

import com.example.energymix.dto.ChargerResponse;
import com.example.energymix.dto.CleanestPeriodResponse;
import com.example.energymix.dto.CreateReservationRequest;
import com.example.energymix.dto.EnergyMixResponse;
import com.example.energymix.dto.ReservationResponse;
import com.example.energymix.entity.Reservation;
import com.example.energymix.exception.ForecastUnavailableException;
import com.example.energymix.service.ChargerService;
import com.example.energymix.service.CleanestPeriodCalculator;
import com.example.energymix.service.MixCalculator;
import com.example.energymix.service.ReservationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api")
public class APIController {
    private static final String OWNER_HEADER = "X-Owner-Id";

    private final MixCalculator mixCalculator;
    private final CleanestPeriodCalculator cleanestPeriodCalculator;
    private final ChargerService chargerService;
    private final ReservationService reservationService;

    public APIController(
            MixCalculator mixCalculator,
            CleanestPeriodCalculator cleanestPeriodCalculator,
            ChargerService chargerService,
            ReservationService reservationService
    ) {
        this.mixCalculator = mixCalculator;
        this.cleanestPeriodCalculator = cleanestPeriodCalculator;
        this.chargerService = chargerService;
        this.reservationService = reservationService;
    }

    @GetMapping("/energy-mix")
    public EnergyMixResponse getEnergyMix() {
        return mixCalculator.getNextThreeDays();
    }

    @GetMapping("/cleanest-period")
    public CleanestPeriodResponse getCleanestPeriod(
            @RequestParam("durationHours") @Min(1) @Max(6) int durationHours
    ) {
        return cleanestPeriodCalculator.getCleanestPeriod(durationHours)
                .orElseThrow(() -> new ForecastUnavailableException(
                        "No complete charging window is available in the current forecast."
                ));
    }

    @GetMapping("/chargers")
    public List<ChargerResponse> getChargers() {
        return chargerService.listAll();
    }

    @PostMapping("/reservations")
    public ResponseEntity<ReservationResponse> createReservation(
            @RequestHeader(OWNER_HEADER) UUID ownerId,
            @Valid @RequestBody CreateReservationRequest request
    ) {
        OffsetDateTime endTime = request.startTime().plusHours(request.durationHours());
        Reservation reservation = reservationService.reserve(
                request.startTime(),
                endTime,
                request.chargerId(),
                ownerId
        );
        ReservationResponse response = ReservationResponse.from(reservation);
        return ResponseEntity
                .created(URI.create("/api/reservations/" + reservation.getId()))
                .body(response);
    }

    @GetMapping("/reservations")
    public List<ReservationResponse> getReservations(@RequestHeader(OWNER_HEADER) UUID ownerId) {
        return reservationService.list(ownerId).stream()
                .map(ReservationResponse::from)
                .toList();
    }

    @DeleteMapping("/reservations/{reservationId}")
    public ResponseEntity<Void> cancelReservation(
            @PathVariable UUID reservationId,
            @RequestHeader(OWNER_HEADER) UUID ownerId
    ) {
        if (!reservationService.cancel(reservationId, ownerId)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }
}
