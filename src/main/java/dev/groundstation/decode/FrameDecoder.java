package dev.groundstation.decode;

import dev.groundstation.domain.RawFrame;
import dev.groundstation.domain.Telemetry;

/** One implementation per message type; DecoderRegistry finds them all as Spring beans. */
public interface FrameDecoder {

    int type();

    /** @throws IllegalArgumentException if the payload is malformed for this type */
    Telemetry decode(RawFrame f);
}
