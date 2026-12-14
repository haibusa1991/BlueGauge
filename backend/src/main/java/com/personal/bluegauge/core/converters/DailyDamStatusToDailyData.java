package com.personal.bluegauge.core.converters;

import com.personal.bluegauge.persistence.entities.DailyDamStatus;
import com.personal.bluegauge.restapi.operations.models.DailyData;
import org.jspecify.annotations.NonNull;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
public class DailyDamStatusToDailyData implements Converter<DailyDamStatus, DailyData> {
	@Override
	public @NonNull DailyData convert(DailyDamStatus source) {

		return DailyData
				.builder()
				.date(source.getDate())
				.currentLevel(source.getLevel())
				.inflow(source.getInflow())
				.outflow(source.getOutflow())
				.build();
	}
}
