package dev.groundstation.api;

import dev.groundstation.domain.Alert;
import dev.groundstation.domain.Pass;
import dev.groundstation.domain.TelemetryEntity;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

/** API response shapes; entities never leave the service layer. */
public final class Dtos {

    private Dtos() {
    }

    public record PassDto(long id, Instant startedAt, Instant endedAt, int framesOk, int framesRejected) {
        static PassDto of(Pass p) {
            return new PassDto(p.getId(), p.getStartedAt(), p.getEndedAt(), p.getFramesOk(), p.getFramesRejected());
        }
    }

    public record TelemetryDto(long id, long passId, String type, Instant receivedAt, String payloadHex, JsonNode decoded) {
        static TelemetryDto of(TelemetryEntity t, JsonMapper json) {
            return new TelemetryDto(t.getId(), t.getPassId(), t.getType(), t.getReceivedAt(), t.getPayloadHex(),
                    json.readTree(t.getDecoded()));
        }
    }

    public record AlertDto(long id, long telemetryId, String field, double value, Double limitLow, Double limitHigh,
                           String severity, Instant raisedAt, Instant clearedAt) {
        static AlertDto of(Alert a) {
            return new AlertDto(a.getId(), a.getTelemetryId(), a.getField(), a.getValue(), a.getLimitLow(),
                    a.getLimitHigh(), a.getSeverity(), a.getRaisedAt(), a.getClearedAt());
        }
    }

    public record ErrorDto(int status, String message) {
    }
}
