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
        for (HistoricalLevel reading : historicalLevels) {
            double level = calculateLevelPercentage(reading.getVolume(), reading.getTotalVolume());
            levelsByDam.computeIfAbsent(reading.getDamCode(), _ -> new HashMap<>())
                    .put(reading.getDate(), level);
        }

        List<LatestReading> latestReadings = dailyDamDataRepository.findLatestByDamCodes(damCodes);
        Map<String, DamData> dataByDam = new HashMap<>();

        for (LatestReading reading : latestReadings) {
            String damCode = reading.getDamCode();
            int currentVolume = reading.getCurrentVolume();
            int totalVolume = reading.getTotalVolume();

            DamData damData = new DamData(
                    calculateLevelPercentage(currentVolume, totalVolume),
                    reading.getInflow(),
                    reading.getOutflow(),
                    reading.getTrend(),
                    currentVolume,
                    reading.getDeadVolume(),
                    totalVolume,
                    levelsByDam.getOrDefault(damCode, Map.of())
            );

            dataByDam.put(damCode, damData);
        }

        return dataByDam;
    }

    private double calculateLevelPercentage(int volume, int totalVolume) {
        double level = 100.0 * volume / totalVolume;
        return level > 100 ? 100 : level;
    }
}
