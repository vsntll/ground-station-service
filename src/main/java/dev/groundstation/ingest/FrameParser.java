package dev.groundstation.ingest;

import dev.groundstation.domain.RawFrame;

import java.time.Clock;
import java.util.Arrays;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Byte-at-a-time parser for v2 frames (docs/protocol.md):
 * SOF | LEN | CCSDS header (6) | data | HMAC tag (16) | CRC-16 (2) | EOF.
 * Checks run cheapest first: CRC, then HMAC, then replay. Not thread-safe: one per connection.
 */
public class FrameParser {

    public static final int SOF = 0x7E;
    public static final int EOF = 0x7F;
    public static final int HEADER_SIZE = 6;
    public static final int MAX_DATA = 64;
    public static final int MIN_BODY = HEADER_SIZE + HmacVerifier.TAG_SIZE;
    public static final int MAX_BODY = MIN_BODY + MAX_DATA;

    enum State { SOF, LEN, BODY, CRC_HI, CRC_LO, EOF }

    private final Consumer<String> onReject;
    private final Clock clock;
    private final HmacVerifier hmac;
    private final ReplayGuard replay = new ReplayGuard();
    private State state = State.SOF;
    private byte[] body;
    private int idx;
    private int crc;

    public FrameParser(Consumer<String> onReject, Clock clock, HmacVerifier hmac) {
        this.onReject = onReject;
        this.clock = clock;
        this.hmac = hmac;
    }

    public Optional<RawFrame> feed(byte b) {
        int v = b & 0xFF; // Java bytes are signed
        switch (state) {
            case SOF -> {
                if (v == SOF) state = State.LEN;
            }
            case LEN -> {
                if (v < MIN_BODY || v > MAX_BODY) {
                    state = State.SOF;
                    onReject.accept("len");
                } else {
                    body = new byte[v];
                    idx = 0;
                    state = State.BODY;
                }
            }
            case BODY -> {
                body[idx++] = b;
                if (idx == body.length) state = State.CRC_HI;
            }
            case CRC_HI -> {
                crc = v << 8;
                state = State.CRC_LO;
            }
            case CRC_LO -> {
                crc |= v;
                state = State.EOF;
            }
            case EOF -> {
                state = State.SOF;
                return v == EOF ? check() : reject("eof");
            }
        }
        return Optional.empty();
    }

    private Optional<RawFrame> check() {
        if (crc != Crc16.ccitt(body.length, body)) return reject("crc");
        if (!hmac.verify(body)) return reject("hmac");
        int apid = ((body[0] & 0x07) << 8) | (body[1] & 0xFF);
        int seq = ((body[2] & 0x3F) << 8) | (body[3] & 0xFF);
        if (!replay.accept(apid, seq)) return reject("replay");
        byte[] data = Arrays.copyOfRange(body, HEADER_SIZE, body.length - HmacVerifier.TAG_SIZE);
        return Optional.of(new RawFrame(apid, seq, data, clock.instant()));
    }

    private Optional<RawFrame> reject(String reason) {
        onReject.accept(reason);
        return Optional.empty();
    }
}
