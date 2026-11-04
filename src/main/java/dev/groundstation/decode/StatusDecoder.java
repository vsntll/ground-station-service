package dev.groundstation.decode;

import dev.groundstation.domain.RawFrame;
import dev.groundstation.domain.Telemetry;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;

@Component
public class StatusDecoder implements FrameDecoder {

    public int type() { return 0x02; }

    public Telemetry decode(RawFrame f) {
        if (f.payload().length != 10) {
            throw new IllegalArgumentException("STATUS payload must be 10 bytes, got " + f.payload().length);
        }
        ByteBuffer b = ByteBuffer.wrap(f.payload()); // big-endian by default
        return new Telemetry.Status(
                Integer.toUnsignedLong(b.getInt()),
                Short.toUnsignedInt(b.getShort()),
                Short.toUnsignedInt(b.getShort()),
                Short.toUnsignedInt(b.getShort()));
    }
}
