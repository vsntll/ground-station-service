package dev.groundstation.ingest;

import dev.groundstation.domain.RawFrame;

import java.time.Clock;
import java.util.Arrays;
import java.util.Optional;
import java.util.function.Consumer;

/** Byte-at-a-time port of packet_parser_feed (firmware/src/packet.c). Not thread-safe: one per connection. */
public class FrameParser {

    public static final int SOF = 0x7E;
    public static final int EOF = 0x7F;
    public static final int MAX_PAYLOAD = 64;

    enum State { SOF, LEN, TYPE, PAYLOAD, CHECKSUM, EOF }

    private final Consumer<String> onReject;
    private final Clock clock;
    private State state = State.SOF;
    private int len;
    private int type;
    private byte[] payload;
    private int idx;
    private int sum;
    private int checksum;

    public FrameParser(Consumer<String> onReject, Clock clock) {
        this.onReject = onReject;
        this.clock = clock;
    }

    public Optional<RawFrame> feed(byte b) {
        int v = b & 0xFF; // Java bytes are signed
        switch (state) {
            case SOF -> {
                if (v == SOF) {
                    sum = 0;
                    state = State.LEN;
                }
            }
            case LEN -> {
                if (v > MAX_PAYLOAD) {
                    reject("len");
                } else {
                    len = v;
                    sum += v;
                    state = State.TYPE;
                }
            }
            case TYPE -> {
                type = v;
                sum += v;
                payload = new byte[len];
                idx = 0;
                state = len > 0 ? State.PAYLOAD : State.CHECKSUM;
            }
            case PAYLOAD -> {
                payload[idx++] = b;
                sum += v;
                if (idx >= len) state = State.CHECKSUM;
            }
            case CHECKSUM -> {
                checksum = v;
                state = State.EOF;
            }
            case EOF -> {
                state = State.SOF;
                if (v != EOF) {
                    onReject.accept("eof");
                } else if (checksum != (sum & 0xFF)) {
                    onReject.accept("checksum");
                } else {
                    return Optional.of(new RawFrame(type, Arrays.copyOf(payload, len), clock.instant()));
                }
            }
        }
        return Optional.empty();
    }

    private void reject(String reason) {
        state = State.SOF;
        onReject.accept(reason);
    }
}
