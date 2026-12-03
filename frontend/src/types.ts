export interface FuelShare {
  fuel: string;
  percentage: number;
}

export interface DailyMix {
  date: string;
  sources: FuelShare[];
  cleanShare: number;
  intervalsAvailable: number;
}

export interface EnergyMixResponse {
  days: (DailyMix | null)[];
}

export interface CleanestPeriodResponse {
  start: string;
  end: string;
  averageClean: number;
}

export interface Charger {
  id: string;
  name: string;
  location: string;
}

export interface Reservation {
  id: string;
  chargerId: string;
  chargerName: string;
  chargerLocation: string;
  startTime: string;
  endTime: string;
  createdAt: string;
}

export interface CreateReservationRequest {
  chargerId: string;
  startTime: string;
  durationHours: number;
}

export interface ApiErrorResponse {
  message: string;
}
