package dev.groundstation.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "alert")
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long telemetryId;
    private String field;
    private double value;
    private Double limitLow;
    private Double limitHigh;
    private String severity;
    private Instant raisedAt;
    private Instant clearedAt;

    protected Alert() {
    }

    public Alert(Long telemetryId, String field, double value, Double limitLow, Double limitHigh,
                 String severity, Instant raisedAt) {
        this.telemetryId = telemetryId;
        this.field = field;
        this.value = value;
        this.limitLow = limitLow;
        this.limitHigh = limitHigh;
        this.severity = severity;
        this.raisedAt = raisedAt;
    }

    public Long getId() { return id; }
    public Long getTelemetryId() { return telemetryId; }
    public String getField() { return field; }
    public double getValue() { return value; }
    public Double getLimitLow() { return limitLow; }
    public Double getLimitHigh() { return limitHigh; }
    public String getSeverity() { return severity; }
    public Instant getRaisedAt() { return raisedAt; }
    public Instant getClearedAt() { return clearedAt; }
}
