package dev.groundstation.ingest;

import dev.groundstation.alert.AlertService;
import dev.groundstation.domain.Pass;
import dev.groundstation.domain.PassRepository;
import dev.groundstation.domain.RawFrame;
import dev.groundstation.domain.Telemetry;
import dev.groundstation.domain.TelemetryEntity;
import dev.groundstation.domain.TelemetryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.util.HexFormat;

/** Called only from the GatewayClient thread, so the current pass needs no locking. */
@Service
public class TelemetryService {

    private static final Logger log = LoggerFactory.getLogger(TelemetryService.class);

    private final PassRepository passes;
    private final TelemetryRepository telemetry;
    private final JsonMapper json;
    private final AlertService alerts;
    private final Clock clock;
    private volatile Long passId;

    public TelemetryService(PassRepository passes, TelemetryRepository telemetry, JsonMapper json,
                            AlertService alerts) {
        this.passes = passes;
        this.telemetry = telemetry;
        this.json = json;
        this.alerts = alerts;
        this.clock = Clock.systemUTC();
    }

    public void passStarted() {
        passId = passes.save(new Pass(clock.instant())).getId();
        log.info("Pass {} started", passId);
    }

    @Transactional
    public void passEnded() {
        if (passId == null) return;
        passes.end(passId, clock.instant());
        log.info("Pass {} ended", passId);
        passId = null;
    }

    @Transactional
    public void frameRejected(String reason) {
        log.debug("Frame rejected: {}", reason);
        if (passId != null) passes.incrementRejected(passId);
    }

    @Transactional
    public TelemetryEntity frameReceived(RawFrame raw, Telemetry t) {
        TelemetryEntity saved = telemetry.save(new TelemetryEntity(passId, t.typeName(), raw.receivedAt(),
                HexFormat.of().formatHex(raw.payload()), json.writeValueAsString(t)));
        passes.incrementOk(passId);
        if (t instanceof Telemetry.Sensor s) alerts.check(s, saved.getId(), raw.receivedAt());
        log.info("Decoded {}", t);
        return saved;
    }
}
