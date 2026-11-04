package dev.groundstation.decode;

import dev.groundstation.domain.RawFrame;
import dev.groundstation.domain.Telemetry;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class ErrorDecoder implements FrameDecoder {

    public int type() { return 0x04; }

    public Telemetry decode(RawFrame f) {
        return new Telemetry.ErrorReport(new String(f.payload(), StandardCharsets.US_ASCII));
    }
}
