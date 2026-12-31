package com.personal.bluegauge.core.services;

import com.personal.bluegauge.persistence.repositories.DailyDamDataRepository;
import com.personal.bluegauge.persistence.repositories.DailyDamDataRepository.HistoricalLevel;
import com.personal.bluegauge.persistence.repositories.DailyDamDataRepository.LatestReading;
import com.personal.bluegauge.persistence.repositories.DamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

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
        return damRepository.findAllDamCodes();
    }

    @Override
    public Map<String, Map<LocalDate, Double>> getHistoricalDamData(List<String> damCodes, LocalDate from, LocalDate to) {

        Map<String, Map<LocalDate, Double>> levelsByDam = dailyDamDataRepository
                .findLevelsByDamCodesAndDateRange(damCodes, from, to)
                .stream()
                .collect(Collectors.groupingBy(
                        HistoricalLevel::getDamCode,
                        Collectors.toMap(
                                HistoricalLevel::getDate,
                                reading -> calculateLevelPercentage(reading.getVolume(), reading.getTotalVolume())
                        )
                ));

		return damCodes
                .stream()
				.distinct()
				.collect(Collectors.toMap(
						Function.identity(),
						damCode -> levelsByDam.getOrDefault(damCode, Map.of())
				));
    }

    @Override
    public Map<String, LatestDamData> getLatestDamData(List<String> damCodes) {

        return dailyDamDataRepository
                .findLatestByDamCodes(damCodes)
                .stream()
                .collect(Collectors.toMap(
                        LatestReading::getDamCode,
                        reading -> new LatestDamData(
                                calculateLevelPercentage(reading.getCurrentVolume(), reading.getTotalVolume()),
                                reading.getInflow(),
                                reading.getOutflow(),
                                reading.getTrend(),
                                reading.getCurrentVolume(),
                                reading.getDeadVolume(),
                                reading.getTotalVolume(),
                                reading.getLocation()
                        )
                ));
    }

    private double calculateLevelPercentage(int volume, int totalVolume) {
        double level = 100.0 * volume / totalVolume;
        return level > 100 ? 100 : level;
    }
}
