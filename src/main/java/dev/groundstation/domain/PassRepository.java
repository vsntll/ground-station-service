package dev.groundstation.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface PassRepository extends JpaRepository<Pass, Long> {

    List<Pass> findAllByOrderByStartedAtDesc();

    // Single UPDATE statements so counters never lose increments to a read-modify-write race.
    @Modifying
    @Query("update Pass p set p.framesOk = p.framesOk + 1 where p.id = :id")
    void incrementOk(Long id);

    @Modifying
    @Query("update Pass p set p.framesRejected = p.framesRejected + 1 where p.id = :id")
    void incrementRejected(Long id);

    @Modifying
    @Query("update Pass p set p.endedAt = :at where p.id = :id")
    void end(Long id, Instant at);
}
