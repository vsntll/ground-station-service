-- A pass is one connection session to the gateway (connect -> disconnect), like a satellite contact.
CREATE TABLE pass (
    id              BIGSERIAL PRIMARY KEY,
    started_at      TIMESTAMPTZ NOT NULL,
    ended_at        TIMESTAMPTZ,
    frames_ok       INTEGER NOT NULL DEFAULT 0,
    frames_rejected INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE telemetry (
    id          BIGSERIAL PRIMARY KEY,
    pass_id     BIGINT NOT NULL REFERENCES pass (id),
    type        VARCHAR(16) NOT NULL,
    received_at TIMESTAMPTZ NOT NULL,
    payload_hex TEXT NOT NULL,
    decoded     JSONB NOT NULL
);
CREATE INDEX telemetry_type_received_at ON telemetry (type, received_at);

CREATE TABLE alert (
    id           BIGSERIAL PRIMARY KEY,
    telemetry_id BIGINT NOT NULL REFERENCES telemetry (id),
    field        VARCHAR(32) NOT NULL,
    value        DOUBLE PRECISION NOT NULL,
    limit_low    DOUBLE PRECISION,
    limit_high   DOUBLE PRECISION,
    severity     VARCHAR(16) NOT NULL,
    raised_at    TIMESTAMPTZ NOT NULL
);
