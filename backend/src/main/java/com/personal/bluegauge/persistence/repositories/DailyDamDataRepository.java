package com.personal.bluegauge.persistence.repositories;

import com.personal.bluegauge.persistence.entities.DailyDamData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface DailyDamDataRepository extends JpaRepository<DailyDamData, UUID> {

    @Query("""
            SELECT MAX(data.date)
            FROM DailyDamData data
            """)
    Optional<LocalDate> findLastUpdated();
}
