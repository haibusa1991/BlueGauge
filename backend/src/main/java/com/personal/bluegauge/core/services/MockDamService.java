package com.personal.bluegauge.core.services;

import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class MockDamService {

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

    public List<Map<String, DamMeasurement>> getDamData(List<String> damCodes) {
        return damCodes.stream()
                .map(code -> code.strip().toUpperCase(Locale.ROOT))
                .filter(measurements::containsKey)
                .distinct()
                .map(code -> Map.of(code, measurements.get(code)))
                .toList();
    }

    public record DamMeasurement(double levelPercentage, double inflow, double outflow, String trend) {
    }
}
