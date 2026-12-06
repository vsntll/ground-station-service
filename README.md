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

