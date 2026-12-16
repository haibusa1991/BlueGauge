package com.personal.bluegauge.core.services;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class MockDamService {

    private static final ZoneId SOFIA = ZoneId.of("Europe/Sofia");
    private static final LocalDate HISTORY_START = LocalDate.of(2020, 1, 1);
    private static final LocalDate BATAK_MISSING_DATE = LocalDate.of(2026, 12, 2);
    private static final LocalDate BATAK_ZERO_DATE = LocalDate.of(2026, 12, 3);

    private final Map<String, DamMeasurement> measurements = new LinkedHashMap<>();

    public MockDamService() {
        measurements.put("ISKAR", new DamMeasurement(78.45, 12.35, 8.20, "INCREASING"));
        measurements.put("BATAK", new DamMeasurement(64.82, 4.50, 6.75, null));
        measurements.put("SRECHENSKA_BARA", new DamMeasurement(83.16, 1.25, 0.80, "INCREASING"));
        measurements.put("HRISTO_SMIRNENSKI", new DamMeasurement(72.31, 0.90, 1.15, "DECREASING"));
        measurements.put("ALEXANDAR_STAMBOLIYSKI", new DamMeasurement(69.54, 7.30, 9.40, "DECREASING"));
        measurements.put("BOLYAM_BEGLIK_SHIROKA_POLYANA", new DamMeasurement(91.08, 0.00, 0.00, "UNCHANGED"));
    }

    public List<String> getDamCodes() {
        return List.copyOf(measurements.keySet());
    }

    public List<Map<String, DamData>> getDamData(List<String> damCodes, LocalDate from, LocalDate to) {
        LocalDate today = LocalDate.now(SOFIA);
        LocalDate historyFrom = from.isBefore(HISTORY_START) ? HISTORY_START : from;
        LocalDate historyTo = to.isAfter(today) ? today : to;

        return damCodes.stream()
                .map(code -> code.strip().toUpperCase(Locale.ROOT))
                .filter(measurements::containsKey)
                .distinct()
                .map(code -> Map.of(code, getDamData(code, today, historyFrom, historyTo)))
                .toList();
    }

    private DamData getDamData(String code, LocalDate today, LocalDate from, LocalDate to) {
        DamMeasurement measurement = measurements.get(code);
        Map<LocalDate, Double> historicalLevels = new LinkedHashMap<>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            Double level = getLevel(code, measurement.typicalLevel(), date);
            if (level != null) {
                historicalLevels.put(date, level);
            }
        }

        return new DamData(getLevel(code, measurement.typicalLevel(), today),
                measurement.inflow(), measurement.outflow(), measurement.trend(), historicalLevels);
    }

    private Double getLevel(String code, double typicalLevel, LocalDate date) {
        if (code.equals("BATAK")) {
            if (date.equals(BATAK_MISSING_DATE)) {
                return null;
            }
            if (date.equals(BATAK_ZERO_DATE)) {
                return 0.0;
            }
        }

        double variation = (date.getDayOfMonth() % 9 - 4) * 0.1;
        return Math.round((typicalLevel + variation) * 100) / 100.0;
    }

    public record DamData(
            Double currentLevel,
            double currentInflow,
            double currentOutflow,
            String currentTrend,
            Map<LocalDate, Double> historicalLevels) {
    }

    private record DamMeasurement(double typicalLevel, double inflow, double outflow, String trend) {
    }
}
