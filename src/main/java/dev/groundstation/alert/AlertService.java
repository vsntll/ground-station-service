package dev.groundstation.alert;

import dev.groundstation.domain.Alert;
import dev.groundstation.domain.AlertRepository;
import dev.groundstation.domain.Telemetry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/** Called from the ingest thread inside TelemetryService's transaction. */
@Service
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);

    private final AlertRepository alerts;
    private final LimitChecker checker;
    private final Map<String, Long> openAlertIds = new HashMap<>();

    public AlertService(AlertRepository alerts, LimitsProperties limits) {
        this.alerts = alerts;
        this.checker = new LimitChecker(limits.sensor());
    }

    public void check(Telemetry.Sensor s, long telemetryId, Instant at) {
        for (LimitChecker.Event e : checker.check(s.limitFields())) {
            switch (e) {
                case LimitChecker.Raised r -> {
                    Alert a = alerts.save(new Alert(telemetryId, r.field(), r.value(), r.limit().low(),
                            r.limit().high(), r.limit().severity(), at));
                    openAlertIds.put(r.field(), a.getId());
                    log.warn("{} alert: {}={} outside [{}, {}]", r.limit().severity(), r.field(), r.value(),
                            r.limit().low(), r.limit().high());
                }
                case LimitChecker.Cleared c -> {
                    Long id = openAlertIds.remove(c.field());
                    if (id != null) alerts.clear(id, at);
                    log.info("Alert cleared: {}={} back in limits", c.field(), c.value());
                }
            }
        }
    }
}
