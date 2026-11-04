package dev.groundstation.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.ColumnTransformer;

import java.time.Instant;

@Entity
@Table(name = "telemetry")
public class TelemetryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long passId;
    private String type;
    private Instant receivedAt;
    private String payloadHex;
    @Column(columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb") // stored as jsonb, mapped as a JSON string
    private String decoded;

    protected TelemetryEntity() {
    }

    public TelemetryEntity(Long passId, String type, Instant receivedAt, String payloadHex, String decoded) {
        this.passId = passId;
        this.type = type;
        this.receivedAt = receivedAt;
        this.payloadHex = payloadHex;
        this.decoded = decoded;
    }

    public Long getId() { return id; }
    public Long getPassId() { return passId; }
    public String getType() { return type; }
    public Instant getReceivedAt() { return receivedAt; }
    public String getPayloadHex() { return payloadHex; }
    public String getDecoded() { return decoded; }
}
