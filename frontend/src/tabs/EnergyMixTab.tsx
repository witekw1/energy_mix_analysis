import { useCallback, useEffect, useMemo, useState } from "react";
import { getEnergyMix } from "../api";
import { formatPercent, formatUkShortDate, getUkCalendarDate } from "../format";
import type { EnergyMixResponse } from "../types";

const CLEAN_FUELS = new Set(["biomass", "nuclear", "hydro", "wind", "solar"]);
const SOURCE_ORDER = ["wind", "solar", "nuclear", "hydro", "biomass", "gas", "coal", "imports", "other"];
const DAY_TITLES = ["Today", "Tomorrow", "Day after"];

function displayFuelName(fuel: string): string {
  return fuel.charAt(0).toUpperCase() + fuel.slice(1).replaceAll("_", " ");
}

export default function EnergyMixTab() {
  const [mix, setMix] = useState<EnergyMixResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadMix = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setMix(await getEnergyMix());
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : "Could not load the energy forecast.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadMix();
  }, [loadMix]);

  const days = useMemo(
    () => Array.from({ length: 3 }, (_, index) => mix?.days[index] ?? null),
    [mix],
  );
  const cleanestDayIndex = useMemo(() => {
    let bestIndex = -1;
    days.forEach((day, index) => {
      if (day && (bestIndex < 0 || day.cleanShare > (days[bestIndex]?.cleanShare ?? -1))) {
        bestIndex = index;
      }
    });
    return bestIndex;
  }, [days]);

  const fuels = useMemo(() => {
    const allFuels = new Set<string>();
    days.forEach((day) => day?.sources.forEach((source) => allFuels.add(source.fuel)));
    return [...allFuels].sort((a, b) => {
      const aIndex = SOURCE_ORDER.indexOf(a.toLowerCase());
      const bIndex = SOURCE_ORDER.indexOf(b.toLowerCase());
      if (aIndex < 0 && bIndex < 0) return a.localeCompare(b);
      if (aIndex < 0) return 1;
      if (bIndex < 0) return -1;
      return aIndex - bIndex;
    });
  }, [days]);

  if (loading && !mix) {
    return <p className="loading-state" role="status">Loading the three-day forecast…</p>;
  }

  if (error && !mix) {
    return (
      <div className="error-state" role="alert">
        <p>{error}</p>
        <button className="quiet-button" type="button" onClick={() => void loadMix()}>Try again</button>
      </div>
    );
  }

  return (
    <section aria-labelledby="mix-heading">
      <div className="section-heading">
        <div>
          <p className="eyebrow">THREE-DAY OUTLOOK</p>
          <h2 id="mix-heading">Where the electricity comes from</h2>
          <p>Daily averages from the half-hour generation forecast.</p>
        </div>
        <button className="quiet-button" type="button" onClick={() => void loadMix()} disabled={loading}>
          {loading ? "Refreshing…" : "Refresh"}
        </button>
      </div>

      {error && <p className="feedback is-error" role="alert">{error}</p>}

      <div className="mix-overview" aria-label="Daily clean-energy share">
        <div className="day-headings">
          <div className="day-headings-label">Clean share</div>
          {days.map((day, index) => {
            const date = day?.date ?? getUkCalendarDate(index);
            const isBest = index === cleanestDayIndex;
            return (
              <div className={`day-score${isBest ? " is-best" : ""}`} key={index}>
                <div className="day-score-label">
                  <span>{DAY_TITLES[index]}</span>
                  {isBest && <strong>Cleanest</strong>}
                </div>
                <span className="day-score-value">{day ? formatPercent(day.cleanShare) : "—"}</span>
                {day ? (
                  <>
                    <div className="meter" role="img" aria-label={`${formatPercent(day.cleanShare)} clean energy`}>
                      <span
                        className={`meter-fill${isBest ? " is-best" : ""}`}
                        style={{ width: `${Math.min(100, Math.max(0, day.cleanShare))}%` }}
                      />
                    </div>
                    <span className="field-hint">{formatUkShortDate(date)} · {day.intervalsAvailable} intervals</span>
                  </>
                ) : (
                  <span className="field-hint">{formatUkShortDate(date)} · no data</span>
                )}
              </div>
            );
          })}
        </div>
      </div>

      <section className="table-section" aria-labelledby="source-table-heading">
        <div className="table-heading">
          <h2 id="source-table-heading">Average share by source</h2>
          <p>Green-labelled sources count toward clean energy.</p>
        </div>
        {fuels.length > 0 ? (
          <div className="table-scroll">
            <table className="mix-table">
              <caption>Average electricity generation share by fuel across the next three UK calendar days.</caption>
              <thead>
                <tr>
                  <th scope="col">Source</th>
                  {days.map((_, index) => (
                    <th scope="col" key={index}>{DAY_TITLES[index]}</th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {fuels.map((fuel) => (
                  <tr key={fuel}>
                    <td>
                      <span className="fuel-cell">
                        {displayFuelName(fuel)}
                        {CLEAN_FUELS.has(fuel.toLowerCase()) && <span className="fuel-kind">Clean</span>}
                      </span>
                    </td>
                    {days.map((day, index) => {
                      const share = day?.sources.find((source) => source.fuel === fuel)?.percentage;
                      return <td key={index}>{day ? formatPercent(share ?? 0) : "—"}</td>;
                    })}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <p className="empty-state">No source breakdown is available yet. Try refreshing the forecast.</p>
        )}
      </section>
    </section>
  );
}
