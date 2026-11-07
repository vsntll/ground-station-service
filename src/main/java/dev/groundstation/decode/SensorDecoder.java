package dev.groundstation.decode;

import dev.groundstation.domain.RawFrame;
import dev.groundstation.domain.Telemetry;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;

@Component
public class SensorDecoder implements FrameDecoder {

    public int type() { return 0x06; }

    public Telemetry decode(RawFrame f) {
        if (f.payload().length != 8) {
            throw new IllegalArgumentException("SENSOR payload must be 8 bytes, got " + f.payload().length);
        }
        ByteBuffer b = ByteBuffer.wrap(f.payload());
        return new Telemetry.Sensor(
                Short.toUnsignedInt(b.getShort()),
                b.getShort() / 10.0,
                Byte.toUnsignedInt(b.get()),
                b.getShort(),
                Byte.toUnsignedInt(b.get()));
    }
}
