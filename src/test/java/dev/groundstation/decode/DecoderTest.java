package dev.groundstation.decode;

import dev.groundstation.domain.RawFrame;
import dev.groundstation.domain.Telemetry;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HexFormat;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DecoderTest {

    final DecoderRegistry registry = new DecoderRegistry(
            List.of(new PingDecoder(), new StatusDecoder(), new SpiDataDecoder(), new ErrorDecoder(), new SensorDecoder()));

    static RawFrame frame(int type, String hex) {
        return new RawFrame(type, 0, HexFormat.of().parseHex(hex), Instant.EPOCH);
    }

    // Vectors: real captured payloads, expected values from host/log_parser output.
    @Test
    void statusMatchesLogParser() {
        assertThat(registry.decode(frame(0x02, "0001adb00015000000 00".replace(" ", ""))))
                .contains(new Telemetry.Status(110000, 21, 0, 0));
        assertThat(registry.decode(frame(0x02, "0001c138001600000000")))
                .contains(new Telemetry.Status(115000, 22, 0, 0));
    }

    @Test
    void statusFieldsAreUnsigned() {
        assertThat(registry.decode(frame(0x02, "ffffffffffffffffffff")))
                .contains(new Telemetry.Status(4294967295L, 65535, 65535, 65535));
    }

    @Test
    void shortStatusPayloadIsRejected() {
        assertThatThrownBy(() -> registry.decode(frame(0x02, "0001"))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void errorDecodesAscii() {
        assertThat(registry.decode(frame(0x04, "68656c6c6f"))).contains(new Telemetry.ErrorReport("hello"));
    }

    @Test
    void unknownTypeIsEmpty() {
        assertThat(registry.decode(frame(0x05, "00"))).isEmpty();
    }

    // Vector captured from the live firmware right after "inject overspeed".
    @Test
    void sensorDecodesSignedFields() {
        assertThat(registry.decode(frame(0x06, "0eaf1b5864ff6205")))
                .contains(new Telemetry.Sensor(3759, 700.0, 100, -158, 0x05));
    }
}
