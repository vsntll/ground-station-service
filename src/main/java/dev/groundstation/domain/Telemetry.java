package dev.groundstation.domain;

import java.util.Map;

/** Decoded telemetry, one record per message type in docs/protocol.md. */
public sealed interface Telemetry {

    String typeName();

    record Ping(byte[] payload) implements Telemetry {
        public String typeName() { return "PING"; }
    }

    record Status(long uptimeMs, int txFrames, int rxFrames, int errFrames) implements Telemetry {
        public String typeName() { return "STATUS"; }
    }

    record SpiData(byte[] data) implements Telemetry {
        public String typeName() { return "SPI_DATA"; }
    }

    record ErrorReport(String message) implements Telemetry {
        public String typeName() { return "ERROR"; }
    }

    record Sensor(int shaftRpm, double exhaustTempC, int fuelValvePct, int setpointErrRpm, int flags)
            implements Telemetry {
        public String typeName() { return "SENSOR"; }

        /** Limit-checked values, keyed by the names used under limits.sensor in application.yml. */
        public Map<String, Double> limitFields() {
            return Map.of("shaftSpeed", (double) shaftRpm, "exhaustTemp", exhaustTempC,
                    "fuelValve", (double) fuelValvePct, "setpointError", (double) setpointErrRpm);
        }
    }
}
