-- Équipements du laboratoire (simulés).
CREATE TABLE equipment (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    type        VARCHAR(30)  NOT NULL,
    room        VARCHAR(50)  NOT NULL,
    bench       VARCHAR(50),
    power_watts INTEGER      NOT NULL,             -- puissance consommée en marche (ON)
    sleep_watts INTEGER      NOT NULL DEFAULT 0,   -- puissance consommée en veille (SLEEP)
    status      VARCHAR(10)  NOT NULL DEFAULT 'ON',
    version     BIGINT       NOT NULL DEFAULT 0,   -- verrouillage optimiste (@Version)
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT ck_equipment_type CHECK (type IN (
        'OSCILLOSCOPE', 'POWER_SUPPLY', 'SIGNAL_GENERATOR', 'MULTIMETER', 'SOLDERING_STATION',
        'PC', 'SERVER', 'NETWORK_SWITCH', 'PRINTER_3D', 'OVEN', 'OTHER')),
    CONSTRAINT ck_equipment_status CHECK (status IN ('ON', 'SLEEP', 'OFF')),
    CONSTRAINT ck_equipment_power CHECK (power_watts > 0 AND sleep_watts >= 0 AND sleep_watts <= power_watts)
);

-- Nom unique sans tenir compte de la casse ("PC A1" = "pc a1").
CREATE UNIQUE INDEX uk_equipment_name ON equipment (LOWER(name));

-- Filtre et vue labo par salle.
CREATE INDEX idx_equipment_room ON equipment (room);
