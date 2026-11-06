package dev.groundstation.api;

import dev.groundstation.api.Dtos.AlertDto;
import dev.groundstation.domain.AlertRepository;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertRepository alerts;

    public AlertController(AlertRepository alerts) {
        this.alerts = alerts;
    }

    @GetMapping
    public List<AlertDto> since(@RequestParam(defaultValue = "1970-01-01T00:00:00Z") Instant since) {
        return alerts.findByRaisedAtGreaterThanEqualOrderByRaisedAtDesc(since).stream().map(AlertDto::of).toList();
    }
}
