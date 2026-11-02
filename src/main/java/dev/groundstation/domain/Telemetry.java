package dev.groundstation.domain;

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
}
