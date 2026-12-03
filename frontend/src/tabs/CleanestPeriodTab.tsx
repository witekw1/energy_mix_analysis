import { useState, type FormEvent } from "react";
import { getCleanestPeriod } from "../api";
import { formatPercent, formatUkDateTime, nextHalfHourBoundary } from "../format";
import type { CleanestPeriodResponse } from "../types";

const HORIZON_MS = 48 * 60 * 60 * 1000;

function clampPercent(value: number): number {
  return Math.min(100, Math.max(0, value));
}

export default function CleanestPeriodTab() {
  const [durationHours, setDurationHours] = useState(3);
  const [result, setResult] = useState<CleanestPeriodResponse | null>(null);
  const [requestedAt, setRequestedAt] = useState<number | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function findWindow(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setLoading(true);
    setError(null);
    setResult(null);
    const requestTime = Date.now();
    setRequestedAt(requestTime);

    try {
      setResult(await getCleanestPeriod(durationHours));
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : "Could not calculate a clean charging window.");
    } finally {
      setLoading(false);
    }
  }

  const start = result ? new Date(result.start).getTime() : 0;
  const end = result ? new Date(result.end).getTime() : 0;
  const horizonStart = requestedAt === null ? 0 : nextHalfHourBoundary(requestedAt);
  const windowLeft = requestedAt === null ? 0 : clampPercent(((start - horizonStart) / HORIZON_MS) * 100);
  const windowWidth = requestedAt === null ? 0 : clampPercent(((end - start) / HORIZON_MS) * 100);

  return (
    <section aria-labelledby="cleanest-heading">
      <div className="section-heading">
        <div>
          <p className="eyebrow">NEXT 48 HOURS</p>
          <h2 id="cleanest-heading">Find a cleaner time to plug in</h2>
          <p>We compare future half-hour forecasts. Your window can cross midnight.</p>
        </div>
      </div>

      <form className="period-controls" onSubmit={findWindow}>
        <div className="field duration-field">
          <label htmlFor="duration-hours">Charging duration</label>
          <select
            id="duration-hours"
            value={durationHours}
            onChange={(event) => setDurationHours(Number(event.target.value))}
          >
            {[1, 2, 3, 4, 5, 6].map((hours) => (
              <option value={hours} key={hours}>{hours} {hours === 1 ? "hour" : "hours"}</option>
            ))}
          </select>
        </div>
        <button className="primary-button" type="submit" disabled={loading}>
          {loading ? "Checking forecast…" : "Find cleanest window"}
        </button>
      </form>

      {error && (
        <div className="error-state" role="alert">
          <p>{error}</p>
          <button className="quiet-button" type="button" onClick={() => setError(null)}>Dismiss</button>
        </div>
      )}

      {!result && !loading && !error && (
        <p className="empty-state">Choose how long you need to charge to compare the next 48 hours.</p>
      )}

      {loading && <p className="loading-state" role="status">Comparing forecast intervals…</p>}

      {result && requestedAt !== null && (
        <div className="window-result" aria-live="polite">
          <p className="eyebrow">BEST WINDOW / {durationHours} {durationHours === 1 ? "HOUR" : "HOURS"}</p>
          <div className="window-scoreline">
            <strong className="window-score">{formatPercent(result.averageClean)}</strong>
            <p className="window-score-label">average clean energy across this charging window</p>
          </div>

          <div className="window-times">
            <div>
              <span className="eyebrow">Start</span>
              <time className="time-value" dateTime={result.start}>{formatUkDateTime(result.start)}</time>
            </div>
            <div>
              <span className="eyebrow">End</span>
              <time className="time-value" dateTime={result.end}>{formatUkDateTime(result.end)}</time>
            </div>
          </div>

          <div className="horizon">
            <div className="horizon-title">
              <span>48-hour horizon</span>
              <span>UK local time</span>
            </div>
            <div
              className="horizon-track"
              role="img"
              aria-label={`Recommended window from ${formatUkDateTime(result.start)} to ${formatUkDateTime(result.end)}`}
            >
              <span
                className="horizon-window"
                style={{ left: `${windowLeft}%`, width: `${Math.max(1.2, windowWidth)}%` }}
              />
            </div>
            <div className="horizon-labels" aria-hidden="true">
              <span>Now</span><span>+12h</span><span>+24h</span><span>+36h</span><span>+48h</span>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}
