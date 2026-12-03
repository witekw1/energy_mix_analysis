package com.example.energymix.service;

import com.example.energymix.entity.Charger;
import com.example.energymix.entity.Reservation;
import com.example.energymix.exception.BookedChargerException;
import com.example.energymix.exception.NotExistingChargerException;
import com.example.energymix.repository.ChargerRepository;
import com.example.energymix.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {
    @Mock
    private ReservationRepository reservations;

    @Mock
    private ChargerRepository chargers;

    private ReservationService reservationService;

    @BeforeEach
    void setUp() {
        reservationService = new ReservationService(reservations, chargers);
    }

    @Test
    void savesReservationWhenChargerExistsAndTimeIsAvailable() {
        UUID chargerId = UUID.fromString("10000000-0000-4000-8000-000000000001");
        UUID ownerId = UUID.fromString("20000000-0000-4000-8000-000000000001");
        OffsetDateTime from = OffsetDateTime.parse("2027-01-01T10:00:00Z");
        OffsetDateTime to = from.plusHours(2);
        Charger charger = new Charger("Riverside Charge Point", "London, UK");

        when(chargers.findById(chargerId)).thenReturn(Optional.of(charger));
        when(reservations.existsByCharger_IdAndStartTimeLessThanAndEndTimeGreaterThan(chargerId, to, from))
                .thenReturn(false);
        when(reservations.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Reservation result = reservationService.reserve(from, to, chargerId, ownerId);

        ArgumentCaptor<Reservation> savedReservation = ArgumentCaptor.forClass(Reservation.class);
        verify(reservations).save(savedReservation.capture());
        assertThat(result).isSameAs(savedReservation.getValue());
        assertThat(result.getCharger()).isSameAs(charger);
        assertThat(result.getOwnerId()).isEqualTo(ownerId);
        assertThat(result.getStartTime()).isEqualTo(from);
        assertThat(result.getEndTime()).isEqualTo(to);
        verify(reservations).existsByCharger_IdAndStartTimeLessThanAndEndTimeGreaterThan(chargerId, to, from);
    }

    @Test
    void throwsWhenChargerDoesNotExist() {
        UUID chargerId = UUID.fromString("10000000-0000-4000-8000-000000000099");
        OffsetDateTime from = OffsetDateTime.parse("2027-01-01T10:00:00Z");

        when(chargers.findById(chargerId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.reserve(from, from.plusHours(1), chargerId, UUID.randomUUID()))
                .isInstanceOf(NotExistingChargerException.class);

        verify(reservations, never()).existsByCharger_IdAndStartTimeLessThanAndEndTimeGreaterThan(
                any(), any(), any()
        );
        verify(reservations, never()).save(any(Reservation.class));
    }

    @Test
    void throwsWhenRequestedTimeOverlapsExistingReservation() {
        UUID chargerId = UUID.fromString("10000000-0000-4000-8000-000000000001");
        OffsetDateTime from = OffsetDateTime.parse("2027-01-01T10:00:00Z");
        OffsetDateTime to = from.plusHours(1);
        Charger charger = new Charger("Riverside Charge Point", "London, UK");

        when(chargers.findById(chargerId)).thenReturn(Optional.of(charger));
        when(reservations.existsByCharger_IdAndStartTimeLessThanAndEndTimeGreaterThan(chargerId, to, from))
                .thenReturn(true);

        assertThatThrownBy(() -> reservationService.reserve(from, to, chargerId, UUID.randomUUID()))
                .isInstanceOf(BookedChargerException.class)
                .hasMessage("This charger is already booked for this period");

        verify(reservations, never()).save(any(Reservation.class));
    }

    @Test
    void cancelsAReservationOwnedByTheRequester() {
        UUID reservationId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        Reservation reservation = new Reservation(
                new Charger("Riverside Charge Point", "London, UK"),
                ownerId,
                OffsetDateTime.parse("2027-01-01T10:00:00Z"),
                OffsetDateTime.parse("2027-01-01T11:00:00Z")
        );
        when(reservations.findByIdAndOwnerId(reservationId, ownerId)).thenReturn(Optional.of(reservation));

        boolean cancelled = reservationService.cancel(reservationId, ownerId);

        assertThat(cancelled).isTrue();
        verify(reservations).delete(reservation);
    }

    @Test
    void doesNotCancelAReservationNotOwnedByTheRequester() {
        UUID reservationId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        when(reservations.findByIdAndOwnerId(reservationId, ownerId)).thenReturn(Optional.empty());

        boolean cancelled = reservationService.cancel(reservationId, ownerId);

        assertThat(cancelled).isFalse();
        verify(reservations, never()).delete(any(Reservation.class));
    }

    @Test
    void listsOnlyReservationsForTheRequestedOwnerInRepositoryOrder() {
        UUID ownerId = UUID.randomUUID();
        List<Reservation> expected = List.of();
        when(reservations.findAllByOwnerIdOrderByStartTimeAsc(ownerId)).thenReturn(expected);

        List<Reservation> result = reservationService.list(ownerId);

        assertThat(result).isSameAs(expected);
        verify(reservations).findAllByOwnerIdOrderByStartTimeAsc(ownerId);
    }
}
