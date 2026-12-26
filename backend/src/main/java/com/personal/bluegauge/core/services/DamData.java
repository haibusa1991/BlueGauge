package com.personal.bluegauge.core.services;

import java.time.LocalDate;
import java.util.Map;

public record DamData(
		Double currentLevel,
		Double currentInflow,
		Double currentOutflow,
		String currentTrend,
		Integer currentVolume,
		Integer deadVolume,
		Integer totalVolume,
		Map<LocalDate, Double> historicalLevels) {
}