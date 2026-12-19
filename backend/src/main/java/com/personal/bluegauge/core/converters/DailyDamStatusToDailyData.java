package com.personal.bluegauge.core.converters;

import com.personal.bluegauge.persistence.entities.DailyDamData;
import com.personal.bluegauge.restapi.operations.models.DailyData;
import org.jspecify.annotations.NonNull;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
public class DailyDamStatusToDailyData implements Converter<DailyDamData, DailyData> {
	@Override
	public @NonNull DailyData convert(DailyDamData source) {

		return DailyData
				.builder()
				.date(source.getDate())
				.currentLevel(source.getLevel())
				.inflow(source.getInflow())
				.outflow(source.getOutflow())
				.build();
	}
}
