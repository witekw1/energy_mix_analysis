package com.example.energymix.service;

import com.example.energymix.entity.Charger;
import com.example.energymix.entity.Reservation;
import com.example.energymix.exception.BookedChargerException;
import com.example.energymix.exception.NotExistingChargerException;
import com.example.energymix.repository.ChargerRepository;
import com.example.energymix.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Creates, lists, and cancels owner-scoped charger reservations. */
@Service
public class ReservationService {
    private final ReservationRepository reservations;
    private final ChargerRepository chargers;

    /**
     * Creates the service with repositories for reservations and chargers.
     *
     * @param reservations repository used to create and find reservations
     * @param chargers repository used to verify the selected charger
     */
    public ReservationService(ReservationRepository reservations, ChargerRepository chargers) {
        this.reservations = reservations;
        this.chargers = chargers;
    }

    /**
     * Reserves a charger for the requested time range if it is available.
     *
     * @param from inclusive reservation start time
     * @param to exclusive reservation end time
     * @param chargerId ID of the charger to reserve
     * @param ownerID browser-owner ID associated with the reservation
     * @return the persisted reservation
     * @throws NotExistingChargerException if the charger does not exist
     * @throws BookedChargerException if another reservation overlaps this time range
     */
    @Transactional
    public Reservation reserve(OffsetDateTime from, OffsetDateTime to, UUID chargerId, UUID ownerID) {
        Optional<Charger> reservedCharger = chargers.findById(chargerId);
        if(reservedCharger.isEmpty()) {
            throw new NotExistingChargerException("This charger doesn't exist");
        }
        if(reservations.existsByCharger_IdAndStartTimeLessThanAndEndTimeGreaterThan(chargerId, to, from)) {
            throw new BookedChargerException("This charger is already booked for this period");
        }
        return reservations.save(new Reservation(reservedCharger.get(), ownerID, from, to));
    }

    /**
     * Lists reservations belonging to the specified owner, ordered by start time.
     *
     * @param ownerID browser-owner ID whose reservations are requested
     * @return that owner's reservations, possibly empty
     */
    @Transactional(readOnly = true)
    public List<Reservation> list(UUID ownerID) {
        return reservations.findAllByOwnerIdOrderByStartTimeAsc(ownerID);
    }

    /**
     * Cancels a reservation only when it belongs to the specified owner.
     *
     * @param reservationID ID of the reservation to cancel
     * @param ownerId owner requesting cancellation
     * @return {@code true} if deleted; {@code false} if absent or not owned by that owner
     */
    @Transactional
    public boolean cancel(UUID reservationID, UUID ownerId) {
        Optional<Reservation> toDelete = reservations.findByIdAndOwnerId(reservationID, ownerId);
        if(toDelete.isEmpty()) {
            return false;
        }
        reservations.delete(toDelete.get());
        return true;
    }

}
