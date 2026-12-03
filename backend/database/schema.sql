CREATE TABLE IF NOT EXISTS chargers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL UNIQUE,
    location VARCHAR(200) NOT NULL
);

CREATE TABLE IF NOT EXISTS reservations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    charger_id UUID NOT NULL REFERENCES chargers(id) ON DELETE RESTRICT,
    owner_id UUID NOT NULL,
    start_time TIMESTAMPTZ NOT NULL,
    end_time TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT reservations_positive_duration CHECK (end_time > start_time)
);

CREATE INDEX IF NOT EXISTS idx_reservations_owner_start
    ON reservations (owner_id, start_time);

CREATE INDEX IF NOT EXISTS idx_reservations_charger_start_end
    ON reservations (charger_id, start_time, end_time);
