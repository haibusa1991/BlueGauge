package com.personal.bluegauge.core.services;

import java.time.LocalDate;
import java.util.Map;

public record DamData(
		Double currentLevel,
		double currentInflow,
		double currentOutflow,
		String currentTrend,
		Map<LocalDate, Double> historicalLevels) {
}