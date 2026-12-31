package com.personal.bluegauge.core.services;

public record LatestDamData(
		Double currentLevel,
		Double currentInflow,
		Double currentOutflow,
		String currentTrend,
		Integer currentVolume,
		Integer deadVolume,
		Integer totalVolume,
		String location) {
}