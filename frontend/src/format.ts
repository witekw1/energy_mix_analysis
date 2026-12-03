const UK_TIME_ZONE = "Europe/London";
const HALF_HOUR_MS = 30 * 60 * 1000;

function partsRecord(parts: Intl.DateTimeFormatPart[]): Record<string, string> {
  return Object.fromEntries(parts.map(({ type, value }) => [type, value]));
}

export function formatPercent(value: number | null | undefined): string {
  if (value === null || value === undefined || !Number.isFinite(value)) return "—";
  return `${new Intl.NumberFormat("en-GB", { maximumFractionDigits: 1 }).format(value)}%`;
}

export function formatUkShortDate(isoDate: string): string {
  const date = new Date(`${isoDate}T12:00:00Z`);
  return new Intl.DateTimeFormat("en-GB", {
    timeZone: UK_TIME_ZONE,
    weekday: "short",
    day: "numeric",
    month: "short",
  }).format(date);
}

export function getUkCalendarDate(daysFromToday: number): string {
  const todayParts = partsRecord(
    new Intl.DateTimeFormat("en-GB", {
      timeZone: UK_TIME_ZONE,
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
    }).formatToParts(new Date()),
  );
  const utcNoon = new Date(
    Date.UTC(
      Number(todayParts.year),
      Number(todayParts.month) - 1,
      Number(todayParts.day) + daysFromToday,
      12,
    ),
  );
  return utcNoon.toISOString().slice(0, 10);
}

export function formatUkDateTime(isoDateTime: string): string {
  return new Intl.DateTimeFormat("en-GB", {
    timeZone: UK_TIME_ZONE,
    weekday: "short",
    day: "numeric",
    month: "short",
    hour: "2-digit",
    minute: "2-digit",
    hourCycle: "h23",
  }).format(new Date(isoDateTime));
}

function ukWallClockFor(instant: number): string {
  const parts = partsRecord(
    new Intl.DateTimeFormat("en-GB", {
      timeZone: UK_TIME_ZONE,
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
      hour: "2-digit",
      minute: "2-digit",
      hourCycle: "h23",
    }).formatToParts(new Date(instant)),
  );
  return `${parts.year}-${parts.month}-${parts.day}T${parts.hour}:${parts.minute}`;
}

/** Convert a datetime-local value interpreted as UK wall time to a UTC ISO string. */
export function ukLocalDateTimeToIso(value: string): string {
  const match = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})$/.exec(value);
  if (!match) throw new Error("Choose a valid UK date and time.");

  const [, year, month, day, hour, minute] = match;
  const wallTimeAsUtc = Date.UTC(Number(year), Number(month) - 1, Number(day), Number(hour), Number(minute));
  const expectedWallTime = `${year}-${month}-${day}T${hour}:${minute}`;

  // Modern UK local times are UTC or UTC+1. Checking both handles the repeated
  // hour at the autumn clock change; the earlier matching instant is chosen.
  const candidates = [wallTimeAsUtc, wallTimeAsUtc - 60 * 60 * 1000]
    .filter((candidate) => ukWallClockFor(candidate) === expectedWallTime)
    .sort((a, b) => a - b);

  if (candidates.length === 0) {
    throw new Error("That UK time does not exist because the clocks change. Choose another time.");
  }

  return new Date(candidates[0]).toISOString();
}

export function nextHalfHourBoundary(timestamp = Date.now()): number {
  return Math.ceil(timestamp / HALF_HOUR_MS) * HALF_HOUR_MS;
}

export function defaultUkReservationStart(): string {
  return ukWallClockFor(nextHalfHourBoundary(Date.now()) + HALF_HOUR_MS);
}
