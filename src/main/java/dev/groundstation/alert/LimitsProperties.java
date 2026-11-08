package dev.groundstation.alert;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

@ConfigurationProperties("limits")
public record LimitsProperties(Map<String, Limit> sensor) {

    /** Either bound may be null (one-sided limit). */
    public record Limit(Double low, Double high, String severity) {

        public boolean violatedBy(double value) {
            return (low != null && value < low) || (high != null && value > high);
        }
    }
}
