# Ground Station Service

[![CI](https://github.com/vsntll/ground-station-service/actions/workflows/ci.yml/badge.svg)](https://github.com/vsntll/ground-station-service/actions/workflows/ci.yml)

A Java service that ingests telemetry packets from the
[Embedded Telemetry Gateway](https://github.com/vsntll/Embedded-Telemetry-Gateway)
and stores them for ground operators. It exposes that telemetry through an API
so operators can monitor device health and spot faults without touching the
hardware.

```
Renode (firmware) --:12345--> bridge --:12346--> ground-station-service --> Postgres
                                                        |
                                                        +--> HTTP :8080 (/api, Swagger)
```

## Quick start

Needs Docker only. The Renode and bridge images build straight from the gateway
repo, so a clean clone of this repo is enough:

```bash
docker compose up
curl localhost:8080/api/telemetry/latest   # newest frame of each type; STATUS uptime keeps rising
nc localhost 12347                         # firmware shell; type "inject overspeed"
curl localhost:8080/api/alerts             # overspeed alert appears within ~5 s
```

Swagger UI is at http://localhost:8080/swagger-ui.html.

| Container | Ports | Role |
|---|---|---|
| `renode` | 12347 (shell) | Simulated Cortex-M4 running the gateway firmware |
| `bridge` | 12346, 12348 (forged-frame demo) | Relays Renode's telemetry UART to TCP clients |
| `postgres` | — | Telemetry, passes and alerts (Flyway migrations) |
| `service` | 8080 | This service |

## What it does

1. **Ingest** (`ingest/`): one TCP connection to the bridge is one *pass*. Each
   frame is checked in order, and rejected frames are counted in
   `gateway.frames.rejected{reason=...}` (`/actuator/metrics`):
   - **crc**: CRC-16-CCITT mismatch (line noise)
   - **hmac**: truncated HMAC-SHA256 tag mismatch (tampering or forgery)
   - **replay**: CCSDS sequence count not newer than the last one seen for that APID
2. **Decode** (`decode/`): one decoder per frame type (PING, STATUS, SPI_DATA,
   ERROR, SENSOR) turns the payload into typed fields, exactly as
   [docs/protocol.md](https://github.com/vsntll/Embedded-Telemetry-Gateway/blob/master/docs/protocol.md)
   in the gateway repo specifies.
3. **Alert** (`alert/`): SENSOR values are compared to the limits in
   `application.yml` (shaft speed, setpoint error, exhaust temperature, fuel
   valve). An alert is raised when a value leaves its band and cleared when it
   returns.

## API

| Endpoint | Returns |
|---|---|
| `GET /api/telemetry/latest` | Newest frame of each type |
| `GET /api/telemetry?type=SENSOR&since=<ISO-8601>&limit=100` | Frames of one type (limit 1–1000) |
| `GET /api/passes`, `GET /api/passes/{id}` | Passes with frames accepted and rejected |
| `GET /api/alerts?since=<ISO-8601>` | Alerts, newest first |
| `GET /actuator/health`, `GET /actuator/metrics` | Health and metrics, including rejection counts |

## Configuration

| Variable | Default | Notes |
|---|---|---|
| `GATEWAY_HMAC_KEY` | none (required) | Must match the firmware's `HMAC_KEY` build flag. Compose uses the demo key `dev-only-hmac-key-change-me`. |
| `GATEWAY_HOST` / `GATEWAY_PORT` | `localhost` / `12346` | Bridge address |
| `DB_URL` / `DB_USER` / `DB_PASSWORD` | `jdbc:postgresql://localhost:5433/groundstation` / `postgres` / `dev` | |

