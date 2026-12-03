# Wattline — Energy Mix and EV Charging

Minimal React and Spring Boot app for checking Great Britain’s energy mix, finding a cleaner charging window, and booking a charger.

## Backend stack

- Java 21 and Spring Boot
- PostgreSQL (Neon or Supabase)
- Carbon Intensity API for generation mix data

## Frontend stack

- React and TypeScript with Vite
- Plain CSS design tokens; no component framework

## Run locally

The backend expects PostgreSQL. Set these environment variables before starting it (or use a local `.env` loaded by your shell):

```text
DATABASE_URL=jdbc:postgresql://<host>/<database>?sslmode=require
DB_USERNAME=<database-user>
DB_PASSWORD=<database-password>
FRONTEND_ORIGIN=http://localhost:5173
```

For Supabase, run `backend/database/schema.sql` and then `backend/database/seed.sql` in the Supabase SQL Editor. The seed script creates three example chargers.

Then run:

```bash
cd backend
mvn spring-boot:run
```

The server listens on port `8080` locally. Set `PORT` in deployment; Spring uses it when present.

In a second terminal, start the frontend:

```bash
cd frontend
npm install
cp .env.example .env.local
npm run dev
```

The Vite server runs at `http://localhost:5173` and calls the backend at `http://localhost:8080/api` by default.

## API

All routes are prefixed with `/api`.

| Method | Route | Purpose |
| --- | --- | --- |
| GET | `/api/energy-mix` | Mix summaries for today and the next two UK calendar days |
| GET | `/api/cleanest-period?durationHours=1` | Cleanest future charging window for 1–6 hours |
| GET | `/api/chargers` | List available chargers |
| POST | `/api/reservations` | Create a reservation |
| GET | `/api/reservations` | List reservations for the owner |
| DELETE | `/api/reservations/{id}` | Cancel an owner's reservation |

Reservation endpoints require an `X-Owner-Id` header containing a UUID. The frontend should generate and persist one UUID per browser (for example, in `localStorage`) and send it on each reservation request. This is a lightweight take-home ownership mechanism, **not authentication**.

Example reservation body:

```json
{
  "chargerId": "10000000-0000-4000-8000-000000000001",
  "startTime": "2027-01-01T10:00:00Z",
  "durationHours": 2
}
```

The backend returns 400 for invalid input, 404 for an unknown charger or reservation not owned by the caller, 409 for a charger-time conflict, and 502/503 when forecast data is unavailable.

## Tests

Run backend tests with:

```bash
cd backend
mvn test
```

Tests cover mix calculations, clean-window selection and missing intervals, reservation service behavior, controller validation, and error mapping.

Frontend checks:

```bash
cd frontend
npm test
npm run build
```


