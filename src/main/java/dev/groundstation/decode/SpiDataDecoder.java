package dev.groundstation.decode;

import dev.groundstation.domain.RawFrame;
import dev.groundstation.domain.Telemetry;
import org.springframework.stereotype.Component;

@Component
public class SpiDataDecoder implements FrameDecoder {

    public int type() { return 0x03; }

    public Telemetry decode(RawFrame f) {
        return new Telemetry.SpiData(f.payload());
    }
}
