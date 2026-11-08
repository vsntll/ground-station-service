package dev.groundstation.domain;

import java.time.Instant;

/** A frame that passed CRC, HMAC and replay checks but is not yet decoded. type = CCSDS APID. */
public record RawFrame(int type, int seq, byte[] payload, Instant receivedAt) {
}
