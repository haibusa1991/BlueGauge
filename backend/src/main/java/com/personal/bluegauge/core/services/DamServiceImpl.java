package com.personal.bluegauge.core.services;

import com.personal.bluegauge.persistence.repositories.DailyDamDataRepository;
import com.personal.bluegauge.persistence.repositories.DailyDamDataRepository.HistoricalLevel;
import com.personal.bluegauge.persistence.repositories.DailyDamDataRepository.LatestReading;
import com.personal.bluegauge.persistence.repositories.DamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DamServiceImpl implements DamService {
    private final DamRepository damRepository;
    private final DailyDamDataRepository dailyDamDataRepository;

    @Override
    public LocalDate getLastDataUpdate() {
        return dailyDamDataRepository
                .findLastUpdated()
                .orElseThrow();
    }

    @Override
    public List<String> getDamCodes() {
        return damRepository
                .findAllDamCodes();
    }

    @Override
    public Map<String, DamData> getDamData(List<String> damCodes, LocalDate from, LocalDate to) {
        List<HistoricalLevel> historicalLevels = dailyDamDataRepository.findLevelsByDamCodesAndDateRange(damCodes, from, to);
        Map<String, Map<LocalDate, Double>> levelsByDam = new HashMap<>();
        for (HistoricalLevel level : historicalLevels) {
            levelsByDam.computeIfAbsent(level.getDamCode(), _ -> new HashMap<>())
                    .put(level.getDate(), level.getLevel());
        }

        List<LatestReading> latestReadings = dailyDamDataRepository.findLatestByDamCodes(damCodes);
        Map<String, DamData> dataByDam = new HashMap<>();

        for (LatestReading reading : latestReadings) {
            String damCode = reading.getDamCode();

            DamData damData = new DamData(
                    reading.getLevel(),
                    reading.getInflow(),
                    reading.getOutflow(),
                    reading.getTrend(),
                    levelsByDam.getOrDefault(damCode, Map.of())
            );

            dataByDam.put(damCode, damData);
        }

        return dataByDam;
    }
}
