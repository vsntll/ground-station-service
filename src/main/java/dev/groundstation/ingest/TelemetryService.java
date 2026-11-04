package dev.groundstation.ingest;

import dev.groundstation.domain.RawFrame;
import dev.groundstation.domain.Telemetry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class TelemetryService {

    private static final Logger log = LoggerFactory.getLogger(TelemetryService.class);

    public void passStarted() {
        log.info("Pass started");
    }

    public void passEnded() {
        log.info("Pass ended");
    }

    public void frameRejected(String reason) {
        log.debug("Frame rejected: {}", reason);
    }

    public void frameReceived(RawFrame raw, Telemetry t) {
        log.info("Decoded {}", t);
    }
}
