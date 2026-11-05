package dev.groundstation.domain;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface TelemetryRepository extends JpaRepository<TelemetryEntity, Long> {

    List<TelemetryEntity> findByTypeAndReceivedAtGreaterThanEqualOrderByReceivedAtDesc(String type, Instant since, Limit limit);

    @Query(value = "select distinct on (type) * from telemetry order by type, received_at desc", nativeQuery = true)
    List<TelemetryEntity> findLatestPerType();
}
