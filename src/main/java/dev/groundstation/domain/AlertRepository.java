package dev.groundstation.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    List<Alert> findByRaisedAtGreaterThanEqualOrderByRaisedAtDesc(Instant since);

    @Modifying
    @Query("update Alert a set a.clearedAt = :at where a.id = :id")
    void clear(Long id, Instant at);
}
