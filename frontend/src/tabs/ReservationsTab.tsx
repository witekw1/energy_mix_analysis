import { useCallback, useEffect, useState, type FormEvent } from "react";
import { cancelReservation, createReservation, getChargers, getReservations } from "../api";
import { defaultUkReservationStart, formatUkDateTime, ukLocalDateTimeToIso } from "../format";
import type { Charger, Reservation } from "../types";

export default function ReservationsTab() {
  const [chargers, setChargers] = useState<Charger[]>([]);
  const [reservations, setReservations] = useState<Reservation[]>([]);
  const [chargerId, setChargerId] = useState("");
  const [startTime, setStartTime] = useState(defaultUkReservationStart);
  const [durationHours, setDurationHours] = useState(2);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [cancellingId, setCancellingId] = useState<string | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    setLoadError(null);
    try {
      const [chargerList, reservationList] = await Promise.all([getChargers(), getReservations()]);
      setChargers(chargerList);
      setReservations(reservationList);
      setChargerId((current) => current || chargerList[0]?.id || "");
    } catch (caught) {
      setLoadError(caught instanceof Error ? caught.message : "Could not load charger information.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadData();
  }, [loadData]);

  async function submitReservation(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setActionError(null);
    setNotice(null);
    setSubmitting(true);

    try {
      const created = await createReservation({
        chargerId,
        startTime: ukLocalDateTimeToIso(startTime),
        durationHours,
      });
      setReservations((current) => [...current, created].sort(
        (a, b) => new Date(a.startTime).getTime() - new Date(b.startTime).getTime(),
      ));
      setStartTime(defaultUkReservationStart());
      setNotice("Reservation created.");
    } catch (caught) {
      setActionError(caught instanceof Error ? caught.message : "Could not create the reservation.");
    } finally {
      setSubmitting(false);
    }
  }

  async function removeReservation(reservation: Reservation) {
    setActionError(null);
    setNotice(null);
    setCancellingId(reservation.id);
    try {
      await cancelReservation(reservation.id);
      setReservations((current) => current.filter((item) => item.id !== reservation.id));
      setNotice(`Reservation at ${reservation.chargerName} cancelled.`);
    } catch (caught) {
      setActionError(caught instanceof Error ? caught.message : "Could not cancel this reservation.");
    } finally {
      setCancellingId(null);
    }
  }

  return (
    <section aria-labelledby="reservations-heading">
      <div className="section-heading">
        <div>
          <p className="eyebrow">CHARGER BOOKINGS</p>
          <h2 id="reservations-heading">Reserve a charger</h2>
          <p>Choose a time that works for you. It does not need to be the cleanest forecast window.</p>
        </div>
        {reservations.length > 0 && (
          <span className="field-hint">{reservations.length} upcoming {reservations.length === 1 ? "reservation" : "reservations"}</span>
        )}
      </div>

      {loadError ? (
        <div className="error-state" role="alert">
          <p>{loadError}</p>
          <button className="quiet-button" type="button" onClick={() => void loadData()}>Reload</button>
        </div>
      ) : loading ? (
        <p className="loading-state" role="status">Loading chargers and reservations…</p>
      ) : (
        <div className="reservation-layout">
          <form className="reservation-form" onSubmit={submitReservation}>
            <h3>New reservation</h3>

            <div className="field">
              <label htmlFor="charger">Charger</label>
              <select
                id="charger"
                value={chargerId}
                onChange={(event) => setChargerId(event.target.value)}
                required
                disabled={chargers.length === 0 || submitting}
              >
                {chargers.length === 0 && <option value="">No chargers available</option>}
                {chargers.map((charger) => (
                  <option value={charger.id} key={charger.id}>{charger.name} · {charger.location}</option>
                ))}
              </select>
            </div>

            <div className="field">
              <label htmlFor="start-time">Start time (UK local time)</label>
              <input
                id="start-time"
                type="datetime-local"
                value={startTime}
                onChange={(event) => setStartTime(event.target.value)}
                required
                disabled={submitting}
                aria-describedby="start-time-hint"
              />
              <p className="field-hint" id="start-time-hint">Times are entered and shown in Europe/London.</p>
            </div>

            <div className="field">
              <label htmlFor="reservation-duration">Duration</label>
              <select
                id="reservation-duration"
                value={durationHours}
                onChange={(event) => setDurationHours(Number(event.target.value))}
                disabled={submitting}
              >
                {[1, 2, 3, 4, 5, 6].map((hours) => (
                  <option value={hours} key={hours}>{hours} {hours === 1 ? "hour" : "hours"}</option>
                ))}
              </select>
            </div>

            {chargers.length === 0 && <p className="feedback is-error">No chargers are configured yet.</p>}
            {actionError && <p className="feedback is-error" role="alert">{actionError}</p>}
            {notice && <p className="feedback is-success" role="status">{notice}</p>}

            <button className="primary-button" type="submit" disabled={submitting || chargers.length === 0}>
              {submitting ? "Reserving…" : "Reserve charger"}
            </button>
          </form>

          <section aria-labelledby="upcoming-heading">
            <div className="table-heading">
              <h2 id="upcoming-heading">Your reservations</h2>
              <p>Listed by start time</p>
            </div>
            {reservations.length === 0 ? (
              <p className="empty-state">No reservations yet. Create one when you’re ready to charge.</p>
            ) : (
              <ul className="reservation-list" aria-label="Your upcoming reservations">
                {reservations.map((reservation) => (
                  <li className="reservation-row" key={reservation.id}>
                    <div>
                      <span className="reservation-name">{reservation.chargerName}</span>
                      <span className="reservation-detail">{reservation.chargerLocation}</span>
                      <span className="reservation-detail">
                        {formatUkDateTime(reservation.startTime)} – {formatUkDateTime(reservation.endTime)}
                      </span>
                    </div>
                    <button
                      className="text-button"
                      type="button"
                      onClick={() => void removeReservation(reservation)}
                      disabled={cancellingId === reservation.id}
                      aria-label={`Cancel reservation at ${reservation.chargerName}`}
                    >
                      {cancellingId === reservation.id ? "Cancelling…" : "Cancel"}
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>
      )}
    </section>
  );
}
