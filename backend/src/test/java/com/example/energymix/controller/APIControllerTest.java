package com.example.energymix.controller;

import com.example.energymix.dto.ChargerResponse;
import com.example.energymix.dto.CleanestPeriodResponse;
import com.example.energymix.dto.EnergyMixResponse;
import com.example.energymix.entity.Charger;
import com.example.energymix.entity.Reservation;
import com.example.energymix.exception.BookedChargerException;
import com.example.energymix.service.ChargerService;
import com.example.energymix.service.CleanestPeriodCalculator;
import com.example.energymix.service.MixCalculator;
import com.example.energymix.service.ReservationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(APIController.class)
class APIControllerTest {
    private static final String OWNER_HEADER = "X-Owner-Id";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MixCalculator mixCalculator;

    @MockitoBean
    private CleanestPeriodCalculator cleanestPeriodCalculator;

    @MockitoBean
    private ChargerService chargerService;

    @MockitoBean
    private ReservationService reservationService;

    @Test
    void returnsEnergyMix() throws Exception {
        when(mixCalculator.getNextThreeDays()).thenReturn(new EnergyMixResponse(List.of()));

        mockMvc.perform(get("/api/energy-mix"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days").isArray())
                .andExpect(jsonPath("$.days.length()").value(0));
    }

    @Test
    void returnsCleanestPeriodForValidDuration() throws Exception {
        when(cleanestPeriodCalculator.getCleanestPeriod(2)).thenReturn(Optional.of(
                new CleanestPeriodResponse(
                        OffsetDateTime.parse("2027-01-01T10:00:00Z"),
                        OffsetDateTime.parse("2027-01-01T12:00:00Z"),
                        new java.math.BigDecimal("72.50")
                )
        ));

        mockMvc.perform(get("/api/cleanest-period").param("durationHours", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageClean").value(72.5));
    }

    @Test
    void rejectsCleanestPeriodDurationOutsideOneToSixHours() throws Exception {
        mockMvc.perform(get("/api/cleanest-period").param("durationHours", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void returnsChargerList() throws Exception {
        when(chargerService.listAll()).thenReturn(List.of(
                new ChargerResponse(UUID.randomUUID(), "Riverside Charge Point", "London, UK")
        ));

        mockMvc.perform(get("/api/chargers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Riverside Charge Point"));
    }

    @Test
    void createsReservationAndReturnsLocation() throws Exception {
        UUID chargerId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        OffsetDateTime start = OffsetDateTime.parse("2099-01-01T10:00:00Z");
        Charger charger = new Charger("Riverside Charge Point", "London, UK");
        Reservation reservation = new Reservation(charger, ownerId, start, start.plusHours(2));
        ReflectionTestUtils.setField(reservation, "id", reservationId);
        when(reservationService.reserve(any(), any(), eq(chargerId), eq(ownerId))).thenReturn(reservation);

        mockMvc.perform(post("/api/reservations")
                        .header(OWNER_HEADER, ownerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "chargerId": "%s",
                                  "startTime": "2099-01-01T10:00:00Z",
                                  "durationHours": 2
                                }
                                """.formatted(chargerId)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/reservations/" + reservationId))
                .andExpect(jsonPath("$.chargerName").value("Riverside Charge Point"))
                .andExpect(jsonPath("$.endTime").value("2099-01-01T12:00:00Z"));

        verify(reservationService).reserve(start, start.plusHours(2), chargerId, ownerId);
    }

    @Test
    void rejectsReservationDurationOutsideOneToSixHours() throws Exception {
        mockMvc.perform(post("/api/reservations")
                        .header(OWNER_HEADER, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "chargerId": "%s",
                                  "startTime": "2099-01-01T10:00:00Z",
                                  "durationHours": 0
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void mapsBookedChargerToConflict() throws Exception {
        UUID chargerId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        when(reservationService.reserve(any(), any(), eq(chargerId), eq(ownerId)))
                .thenThrow(new BookedChargerException("This charger is already booked for this period"));

        mockMvc.perform(post("/api/reservations")
                        .header(OWNER_HEADER, ownerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "chargerId": "%s",
                                  "startTime": "2099-01-01T10:00:00Z",
                                  "durationHours": 1
                                }
                                """.formatted(chargerId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This charger is already booked for this period"));
    }

    @Test
    void listsReservationsForOwner() throws Exception {
        UUID ownerId = UUID.randomUUID();
        OffsetDateTime start = OffsetDateTime.parse("2099-01-01T10:00:00Z");
        Charger charger = new Charger("Riverside Charge Point", "London, UK");
        when(reservationService.list(ownerId)).thenReturn(List.of(
                new Reservation(charger, ownerId, start, start.plusHours(1))
        ));

        mockMvc.perform(get("/api/reservations").header(OWNER_HEADER, ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].chargerName").value("Riverside Charge Point"));
    }

    @Test
    void cancelsOwnedReservation() throws Exception {
        UUID reservationId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        when(reservationService.cancel(reservationId, ownerId)).thenReturn(true);

        mockMvc.perform(delete("/api/reservations/{reservationId}", reservationId)
                        .header(OWNER_HEADER, ownerId))
                .andExpect(status().isNoContent());

        verify(reservationService).cancel(reservationId, ownerId);
    }

    @Test
    void returnsNotFoundWhenReservationDoesNotBelongToOwner() throws Exception {
        UUID reservationId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        when(reservationService.cancel(reservationId, ownerId)).thenReturn(false);

        mockMvc.perform(delete("/api/reservations/{reservationId}", reservationId)
                        .header(OWNER_HEADER, ownerId))
                .andExpect(status().isNotFound());
    }
}
