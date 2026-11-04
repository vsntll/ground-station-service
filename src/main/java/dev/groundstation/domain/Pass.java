package dev.groundstation.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "pass")
public class Pass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Instant startedAt;
    private Instant endedAt;
    private int framesOk;
    private int framesRejected;

    protected Pass() {
    }

    public Pass(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Long getId() { return id; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }
    public int getFramesOk() { return framesOk; }
    public int getFramesRejected() { return framesRejected; }
}
