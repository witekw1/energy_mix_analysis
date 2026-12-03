import type {
  ApiErrorResponse,
  Charger,
  CleanestPeriodResponse,
  CreateReservationRequest,
  EnergyMixResponse,
  Reservation,
} from "./types";

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080/api").replace(/\/+$/, "");
const OWNER_STORAGE_KEY = "wattline.owner-id";

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, init);

  if (!response.ok) {
    const body = (await response.json().catch(() => null)) as ApiErrorResponse | null;
    throw new Error(body?.message ?? `Request failed (${response.status}).`);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return (await response.json()) as T;
}

function getOwnerId(): string {
  const existing = window.localStorage.getItem(OWNER_STORAGE_KEY);
  if (existing) return existing;

  const created = window.crypto.randomUUID();
  window.localStorage.setItem(OWNER_STORAGE_KEY, created);
  return created;
}

function ownerHeaders(): HeadersInit {
  return { "X-Owner-Id": getOwnerId() };
}

export function getEnergyMix(): Promise<EnergyMixResponse> {
  return request<EnergyMixResponse>("/energy-mix");
}

export function getCleanestPeriod(durationHours: number): Promise<CleanestPeriodResponse> {
  const params = new URLSearchParams({ durationHours: String(durationHours) });
  return request<CleanestPeriodResponse>(`/cleanest-period?${params}`);
}

export function getChargers(): Promise<Charger[]> {
  return request<Charger[]>("/chargers");
}

export function getReservations(): Promise<Reservation[]> {
  return request<Reservation[]>("/reservations", { headers: ownerHeaders() });
}

export function createReservation(body: CreateReservationRequest): Promise<Reservation> {
  return request<Reservation>("/reservations", {
    method: "POST",
    headers: {
      ...ownerHeaders(),
      "Content-Type": "application/json",
    },
    body: JSON.stringify(body),
  });
}

export function cancelReservation(id: string): Promise<void> {
  return request<void>(`/reservations/${encodeURIComponent(id)}`, {
    method: "DELETE",
    headers: ownerHeaders(),
  });
}
