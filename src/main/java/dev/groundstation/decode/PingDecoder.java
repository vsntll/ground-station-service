package dev.groundstation.decode;

import dev.groundstation.domain.RawFrame;
import dev.groundstation.domain.Telemetry;
import org.springframework.stereotype.Component;

@Component
public class PingDecoder implements FrameDecoder {

    public int type() { return 0x01; }

    public Telemetry decode(RawFrame f) {
        return new Telemetry.Ping(f.payload());
    }
}
