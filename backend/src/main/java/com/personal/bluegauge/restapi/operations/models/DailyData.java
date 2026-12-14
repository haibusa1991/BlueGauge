package com.personal.bluegauge.restapi.operations.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@Builder
@AllArgsConstructor
public class DailyData {
	private LocalDate date;
	private Integer currentLevel;
	private Integer inflow;
	private Integer outflow;
}
