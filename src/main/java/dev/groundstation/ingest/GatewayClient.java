package dev.groundstation.ingest;

import dev.groundstation.decode.DecoderRegistry;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Clock;
import java.time.Duration;

/** Reads the bridge's byte stream on a dedicated thread; one connection = one pass. */
@Component
public class GatewayClient implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(GatewayClient.class);
    private static final Duration MAX_BACKOFF = Duration.ofSeconds(30);

    private final String host;
    private final int port;
    private final DecoderRegistry decoders;
    private final TelemetryService service;
    private final MeterRegistry meters;
    private final HmacVerifier hmac;
    private volatile boolean running;
    private volatile Socket socket;
    private Thread thread;

    public GatewayClient(@Value("${gateway.host:localhost}") String host,
                         @Value("${gateway.port:12346}") int port,
                         @Value("${gateway.hmac-key}") String hmacKey,
                         DecoderRegistry decoders, TelemetryService service, MeterRegistry meters) {
        this.host = host;
        this.port = port;
        this.decoders = decoders;
        this.service = service;
        this.meters = meters;
        this.hmac = new HmacVerifier(hmacKey);
    }

    @Override
    public void start() {
        running = true;
        thread = Thread.ofPlatform().name("gateway-client").daemon().start(this::loop);
    }

    @Override
    public void stop() {
        running = false;
        closeQuietly();
        thread.interrupt();
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    private void loop() {
        Duration backoff = Duration.ofSeconds(1);
        while (running) {
            try (Socket s = new Socket()) {
                socket = s;
                s.connect(new InetSocketAddress(host, port), 5000);
                log.info("Connected to bridge {}:{}", host, port);
                backoff = Duration.ofSeconds(1);
                service.passStarted();
                try {
                    read(s.getInputStream());
                } finally {
                    service.passEnded();
                }
            } catch (IOException e) {
                if (running) log.warn("Bridge connection lost ({}); retrying in {}s", e.getMessage(), backoff.toSeconds());
            }
            if (!running) break;
            try {
                Thread.sleep(backoff);
            } catch (InterruptedException e) {
                break;
            }
            backoff = backoff.multipliedBy(2).compareTo(MAX_BACKOFF) > 0 ? MAX_BACKOFF : backoff.multipliedBy(2);
        }
    }

    private void read(InputStream in) throws IOException {
        FrameParser parser = new FrameParser(this::reject, Clock.systemUTC(), hmac);
        byte[] buf = new byte[512];
        int n;
        while ((n = in.read(buf)) != -1) {
            for (int i = 0; i < n; i++) {
                parser.feed(buf[i]).ifPresent(raw -> {
                    try {
                        decoders.decode(raw).ifPresent(t -> service.frameReceived(raw, t));
                    } catch (IllegalArgumentException e) {
                        reject("decode");
                        log.warn("Undecodable frame type {}: {}", raw.type(), e.getMessage());
                    }
                });
            }
        }
        throw new IOException("bridge closed the connection");
    }

    private void reject(String reason) {
        meters.counter("gateway.frames.rejected", "reason", reason).increment();
        service.frameRejected(reason);
    }

    private void closeQuietly() {
        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) {
        }
    }
}
