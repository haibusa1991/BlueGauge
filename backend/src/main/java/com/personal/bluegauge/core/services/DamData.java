package com.personal.bluegauge.core.services;

import java.time.LocalDate;
import java.util.Map;

public record DamData(
		Double currentLevel,
		Double currentInflow,
		Double currentOutflow,
		String currentTrend,
		Map<LocalDate, Double> historicalLevels) {
}