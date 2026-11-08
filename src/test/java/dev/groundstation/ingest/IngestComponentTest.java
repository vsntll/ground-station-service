package dev.groundstation.ingest;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full ingest path against a real Postgres: a fake bridge on a random port serves canned v2 frames,
 * and the results are read back through the REST API.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class IngestComponentTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    static final ServerSocket FAKE_BRIDGE = openFakeBridge();

    @DynamicPropertySource
    static void gateway(DynamicPropertyRegistry r) {
        r.add("gateway.host", () -> "localhost");
        r.add("gateway.port", FAKE_BRIDGE::getLocalPort);
        r.add("gateway.hmac-key", () -> FrameParserTest.KEY);
    }

    @Autowired
    MockMvc mvc;

    @AfterAll
    static void closeBridge() throws IOException {
        FAKE_BRIDGE.close();
    }

    /** One STATUS frame, then three over-speed SENSOR samples (3900 rpm, setpoint error -300) to trip the debounce. */
    static ServerSocket openFakeBridge() {
        try {
            ServerSocket server = new ServerSocket(0);
            Thread.ofPlatform().daemon().start(() -> {
                try (Socket s = server.accept()) {
                    OutputStream out = s.getOutputStream();
                    out.write(FrameParserTest.frame(0x02, 0, HexFormat.of().parseHex("00001388000400000000"),
                            FrameParserTest.KEY));
                    for (int seq = 0; seq < 3; seq++) {
                        out.write(FrameParserTest.frame(0x06, seq, HexFormat.of().parseHex("0f3c157c32fed400"),
                                FrameParserTest.KEY));
                    }
                    out.flush();
                    Thread.sleep(Long.MAX_VALUE); // hold the connection open: one pass, no reconnects
                } catch (IOException | InterruptedException ignored) {
                }
            });
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void framesFromTheBridgeAreStoredDecodedAndAlertedOn() throws Exception {
        awaitAssert(() -> mvc.perform(get("/api/alerts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.field == 'shaftSpeed')].value").value(3900.0))
                .andExpect(jsonPath("$[?(@.field == 'shaftSpeed')].severity").value("CRITICAL")));

        mvc.perform(get("/api/telemetry").param("type", "STATUS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].decoded.uptimeMs").value(5000))
                .andExpect(jsonPath("$[0].decoded.txFrames").value(4));

        mvc.perform(get("/api/telemetry").param("type", "SENSOR"))
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].decoded.shaftRpm").value(3900))
                .andExpect(jsonPath("$[0].decoded.setpointErrRpm").value(-300));

        mvc.perform(get("/api/passes"))
                .andExpect(jsonPath("$[0].framesOk").value(4))
                .andExpect(jsonPath("$[0].framesRejected").value(0));
    }

    interface Check {
        void run() throws Exception;
    }

    /** Ingest runs on its own thread, so poll until the API reflects it (or give up after 15 s). */
    static void awaitAssert(Check check) throws Exception {
        Instant deadline = Instant.now().plus(Duration.ofSeconds(15));
        while (true) {
            try {
                check.run();
                return;
            } catch (AssertionError e) {
                if (Instant.now().isAfter(deadline)) throw e;
                Thread.sleep(200);
            }
        }
    }
}
