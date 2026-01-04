package com.personal.bluegauge.core.commands.v1.damdata;

import com.personal.bluegauge.persistence.entities.Dam;
import com.personal.bluegauge.persistence.enumeration.DamName;
import com.personal.bluegauge.persistence.repositories.DailyDamStatusRepository;
import com.personal.bluegauge.persistence.repositories.DamRepository;
import com.personal.bluegauge.restapi.operations.models.DailyData;
import com.personal.bluegauge.restapi.operations.models.DamData;
import com.personal.bluegauge.restapi.operations.v1.getdamdata.GetDamData;
import com.personal.bluegauge.restapi.operations.v1.getdamdata.GetDamDataInput;
import com.personal.bluegauge.restapi.operations.v1.getdamdata.GetDamDataResult;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.ConversionService;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Component
@RequiredArgsConstructor
public class GetDamDataProcessor implements GetDamData {
	private final DamRepository damRepository;
	private final DailyDamStatusRepository dailyDamStatusRepository;
	private final ConversionService conversionService;

	private DamName mapDamName(String damName) {
		try {
			return DamName.valueOf(damName.toUpperCase().trim());
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	@Override
	public GetDamDataResult execute(GetDamDataInput input) {

		List<DamName> damNames = input.getDamName()
				.stream()
				.map(this::mapDamName)
				.filter(Objects::nonNull)
				.toList();

		List<DamData> damData = damRepository.findAllByNameIn(damNames)
				.stream()
				.map(dam -> addDailyDataToDamData(dam, input.getStartDate(), input.getEndDate()))
				.toList();

		return GetDamDataResult
				.builder()
				.damData(damData)
				.build();
	}

	private DamData addDailyDataToDamData(Dam dam, LocalDate starDate, LocalDate endDate) {
		List<DailyData> dailyData = dailyDamStatusRepository
				.findAllByDamAndDateBetween(dam, starDate, endDate)
				.stream()
				.map(dailyDamStatus -> conversionService.convert(dailyDamStatus, DailyData.class))
				.toList();

		return conversionService.convert(dam, DamData.class)
				.toBuilder()
				.dailyData(dailyData)
				.build();
	}
}
