package dev.groundstation.ingest;

import dev.groundstation.domain.RawFrame;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FrameParserTest {

    static final String KEY = "dev-only-hmac-key-change-me";
    static final HexFormat HEX = HexFormat.of();

    // Captured from the live firmware (v2, default key): STATUS, APID 2, seq 0, uptime 5000 ms, tx 4.
    static final String CAPTURED_STATUS =
            "7e200002c0000019000013880004000000008c98d7dc7a307ee5647e18219311c06368f67f";

    final List<String> rejects = new ArrayList<>();
    final FrameParser parser = new FrameParser(rejects::add, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
            new HmacVerifier(KEY));

    /** Builds a v2 frame the way firmware/src/packet.c does. */
    static byte[] frame(int apid, int seq, byte[] data, String key) {
        byte[] body = new byte[FrameParser.HEADER_SIZE + data.length + HmacVerifier.TAG_SIZE];
        int dataLen = data.length + HmacVerifier.TAG_SIZE - 1;
        body[0] = (byte) ((apid >> 8) & 0x07);
        body[1] = (byte) apid;
        body[2] = (byte) (0xC0 | ((seq >> 8) & 0x3F));
        body[3] = (byte) seq;
        body[4] = (byte) (dataLen >> 8);
        body[5] = (byte) dataLen;
        System.arraycopy(data, 0, body, FrameParser.HEADER_SIZE, data.length);
        byte[] tag = new HmacVerifier(key).tag(body, FrameParser.HEADER_SIZE + data.length);
        System.arraycopy(tag, 0, body, FrameParser.HEADER_SIZE + data.length, HmacVerifier.TAG_SIZE);
        return wrap(body);
    }

    /** SOF | LEN | body | CRC | EOF, with a correct CRC for whatever body is given. */
    static byte[] wrap(byte[] body) {
        int crc = Crc16.ccitt(body.length, body);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(FrameParser.SOF);
        out.write(body.length);
        out.writeBytes(body);
        out.write(crc >> 8);
        out.write(crc);
        out.write(FrameParser.EOF);
        return out.toByteArray();
    }

    static byte[] status(int seq) {
        return frame(0x02, seq, HEX.parseHex("0001adb00015000000" + "00"), KEY);
    }

    List<RawFrame> feed(byte[] bytes) {
        List<RawFrame> out = new ArrayList<>();
        for (byte b : bytes) parser.feed(b).ifPresent(out::add);
        return out;
    }

    @Test
    void capturedFirmwareFrameVerifies() {
        List<RawFrame> frames = feed(HEX.parseHex(CAPTURED_STATUS));
        assertThat(rejects).isEmpty();
        assertThat(frames).singleElement().satisfies(f -> {
            assertThat(f.type()).isEqualTo(0x02);
            assertThat(f.seq()).isZero();
            assertThat(HEX.formatHex(f.payload())).isEqualTo("00001388000400000000");
        });
    }

    @Test
    void flippedDataBitFailsCrc() {
        byte[] f = status(0);
        f[2 + FrameParser.HEADER_SIZE] ^= 0x01;
        assertThat(feed(f)).isEmpty();
        assertThat(rejects).containsExactly("crc");
    }

    @Test
    void flippedBitWithFixedCrcFailsHmac() {
        byte[] f = status(0);
        byte[] body = Arrays.copyOfRange(f, 2, f.length - 3);
        body[FrameParser.HEADER_SIZE] ^= 0x01;
        assertThat(feed(wrap(body))).isEmpty();
        assertThat(rejects).containsExactly("hmac");
    }

    @Test
    void wrongKeyFailsHmac() {
        assertThat(feed(frame(0x02, 0, new byte[10], "attacker-key"))).isEmpty();
        assertThat(rejects).containsExactly("hmac");
    }

    @Test
    void resentPacketIsRejectedAsReplay() {
        assertThat(feed(status(5))).hasSize(1);
        assertThat(feed(status(5))).isEmpty();
        assertThat(feed(status(4))).isEmpty();
        assertThat(rejects).containsExactly("replay", "replay");
        assertThat(feed(status(6))).hasSize(1);
    }

    @Test
    void replayTrackingIsPerApid() {
        assertThat(feed(status(5))).hasSize(1);
        assertThat(feed(frame(0x06, 5, new byte[8], KEY))).hasSize(1);
    }

    @Test
    void sequenceWrapIsAccepted() {
        assertThat(feed(status(16383))).hasSize(1);
        assertThat(feed(status(0))).hasSize(1);
        assertThat(rejects).isEmpty();
    }

    @Test
    void lenOutOfRangeIsRejected() {
        assertThat(feed(HEX.parseHex("7e57"))).isEmpty(); // 87 > 6 + 64 + 16
        assertThat(feed(HEX.parseHex("7e15"))).isEmpty(); // 21 < 6 + 16
        assertThat(rejects).containsExactly("len", "len");
    }

    @Test
    void missingEofIsRejected() {
        byte[] f = status(0);
        f[f.length - 1] = 0x00;
        assertThat(feed(f)).isEmpty();
        assertThat(rejects).containsExactly("eof");
    }

    @Test
    void frameSplitAcrossTwoReads() {
        byte[] f = status(0);
        assertThat(feed(Arrays.copyOfRange(f, 0, 9))).isEmpty();
        assertThat(feed(Arrays.copyOfRange(f, 9, f.length))).hasSize(1);
    }

    @Test
    void garbageBeforeSofIsSkipped() {
        byte[] f = status(0);
        byte[] withGarbage = new byte[f.length + 4];
        System.arraycopy(new byte[] {0x00, (byte) 0xFF, 0x12, 0x34}, 0, withGarbage, 0, 4);
        System.arraycopy(f, 0, withGarbage, 4, f.length);
        assertThat(feed(withGarbage)).hasSize(1);
        assertThat(rejects).isEmpty();
    }
}
