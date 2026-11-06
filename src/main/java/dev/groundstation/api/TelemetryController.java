package dev.groundstation.api;

import dev.groundstation.api.Dtos.TelemetryDto;
import dev.groundstation.domain.TelemetryRepository;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.data.domain.Limit;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/telemetry")
public class TelemetryController {

    private final TelemetryRepository telemetry;
    private final JsonMapper json;

    public TelemetryController(TelemetryRepository telemetry, JsonMapper json) {
        this.telemetry = telemetry;
        this.json = json;
    }

    @GetMapping
    public List<TelemetryDto> query(
            @RequestParam @Pattern(regexp = "PING|STATUS|SPI_DATA|ERROR|SENSOR",
                    message = "must be one of PING, STATUS, SPI_DATA, ERROR, SENSOR") String type,
            @RequestParam(defaultValue = "1970-01-01T00:00:00Z") Instant since,
            @RequestParam(defaultValue = "100") @Min(1) @Max(1000) int limit) {
        return telemetry.findByTypeAndReceivedAtGreaterThanEqualOrderByReceivedAtDesc(type, since, Limit.of(limit))
                .stream().map(t -> TelemetryDto.of(t, json)).toList();
    }

    @GetMapping("/latest")
    public List<TelemetryDto> latest() {
        return telemetry.findLatestPerType().stream().map(t -> TelemetryDto.of(t, json)).toList();
    }
}
