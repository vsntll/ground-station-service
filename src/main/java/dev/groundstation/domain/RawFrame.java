package dev.groundstation.domain;

import java.time.Instant;

/** A frame that passed link-layer checks (SOF, LEN, checksum, EOF) but is not yet decoded. */
public record RawFrame(int type, byte[] payload, Instant receivedAt) {
}
