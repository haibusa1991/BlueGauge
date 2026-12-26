package com.personal.bluegauge.persistence.repositories;

import com.personal.bluegauge.persistence.entities.DailyDamData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DailyDamDataRepository extends JpaRepository<DailyDamData, UUID> {

    @Query("""
            SELECT MAX(data.date)
            FROM DailyDamData data
            """)
    Optional<LocalDate> findLastUpdated();

    @Query(value = """
            SELECT dam.code AS "damCode", latest.level AS "currentVolume",
                   dam.total_volume AS "totalVolume", dam.dead_volume AS "deadVolume",
                   latest.inflow, latest.outflow, latest.trend
            FROM dams dam
            CROSS JOIN LATERAL (
                SELECT data.level, data.inflow, data.outflow, data.trend
                FROM daily_dam_data data
                WHERE data.dam_code = dam.code
                ORDER BY data.date DESC
                LIMIT 1
            ) latest
            WHERE dam.code IN (:damCodes)
            """, nativeQuery = true)
    List<LatestReading> findLatestByDamCodes(@Param("damCodes") List<String> damCodes);

    @Query(value = """
            SELECT data.dam_code AS "damCode", data.date, data.level AS volume,
                   dam.total_volume AS "totalVolume"
            FROM daily_dam_data data
            JOIN dams dam ON dam.code = data.dam_code
            WHERE data.dam_code IN (:damCodes) AND data.date BETWEEN :from AND :to
            """, nativeQuery = true)
    List<HistoricalLevel> findLevelsByDamCodesAndDateRange(
            @Param("damCodes") List<String> damCodes,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    interface LatestReading {
        String getDamCode();

        Integer getCurrentVolume();

        Integer getTotalVolume();

        Integer getDeadVolume();

        Double getInflow();

        Double getOutflow();

        String getTrend();
    }

    interface HistoricalLevel {
        String getDamCode();

        LocalDate getDate();

        Integer getVolume();

        Integer getTotalVolume();
    }
}
