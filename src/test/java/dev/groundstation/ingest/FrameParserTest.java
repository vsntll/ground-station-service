package dev.groundstation.ingest;

import dev.groundstation.domain.RawFrame;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FrameParserTest {

    // Captured from the live stack; log_parser decodes it as uptime 110000 ms, tx 21.
    static final String STATUS = "7e0a020001adb0001500000000" + "7f7f";

    final List<String> rejects = new ArrayList<>();
    final FrameParser parser = new FrameParser(rejects::add, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));

    List<RawFrame> feed(String hex) {
        List<RawFrame> out = new ArrayList<>();
        for (byte b : HexFormat.of().parseHex(hex)) parser.feed(b).ifPresent(out::add);
        return out;
    }

    @Test
    void validStatusFrame() {
        List<RawFrame> frames = feed(STATUS);
        assertThat(frames).hasSize(1);
        assertThat(frames.get(0).type()).isEqualTo(0x02);
        assertThat(frames.get(0).payload()).hasSize(10);
        assertThat(rejects).isEmpty();
    }

    @Test
    void badChecksumIsRejected() {
        assertThat(feed("7e0a020001adb0001500000000" + "007f")).isEmpty();
        assertThat(rejects).containsExactly("checksum");
    }

    @Test
    void lenOver64IsRejected() {
        assertThat(feed("7e41")).isEmpty();
        assertThat(rejects).containsExactly("len");
    }

    @Test
    void missingEofIsRejected() {
        assertThat(feed("7e0a020001adb0001500000000" + "7f00")).isEmpty();
        assertThat(rejects).containsExactly("eof");
    }

    @Test
    void frameSplitAcrossTwoReads() {
        assertThat(feed(STATUS.substring(0, 12))).isEmpty();
        assertThat(feed(STATUS.substring(12))).hasSize(1);
    }

    @Test
    void garbageBeforeSofIsSkipped() {
        assertThat(feed("00ff1234" + STATUS)).hasSize(1);
        assertThat(rejects).isEmpty();
    }

    @Test
    void parserRecoversAfterRejection() {
        assertThat(feed("7e41" + STATUS)).hasSize(1);
    }
}
