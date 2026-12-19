package com.personal.bluegauge.core.services;

import com.personal.bluegauge.persistence.entities.Dam;
import com.personal.bluegauge.persistence.repositories.DailyDamStatusRepository;
import com.personal.bluegauge.persistence.repositories.DamRepository;
import com.personal.bluegauge.restapi.operations.models.DailyData;
import com.personal.bluegauge.restapi.operations.models.DamData;
import com.personal.bluegauge.restapi.operations.v1.getdamdata.GetDamsLevelsInput;
import com.personal.bluegauge.restapi.operations.v1.getdamdata.GetDamsLevelsResult;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.ConversionService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class DamService {
	private final DamRepository damRepository;
	private final DailyDamStatusRepository dailyDamStatusRepository;
	private final ConversionService conversionService;


	public GetDamsLevelsResult getDamsLevels(GetDamsLevelsInput input) {
		return null;
//		List<DamName> damNames = input.getDamNames()
//				.stream()
//				.map(this::mapDamName)
//				.filter(Objects::nonNull)
//				.toList();
//
//		LocalDate startDate = conversionService.convert(input.getStartDate(), LocalDate.class);
//		LocalDate endDate = conversionService.convert(input.getEndDate(), LocalDate.class);
//
//		List<DamData> damData = damRepository.findAllByNameIn(damNames)
//				.stream()
//				.map(dam -> addDailyDataToDamData(dam, startDate, endDate))
//				.toList();
//
//		return GetDamsLevelsResult
//				.builder()
//				.damData(damData)
//				.build();
//	}
//
//	private DamData addDailyDataToDamData(Dam dam, LocalDate starDate, LocalDate endDate) {
//		List<DailyData> dailyData = dailyDamStatusRepository
//				.findAllByDamAndDateBetween(dam, starDate, endDate)
//				.stream()
//				.map(dailyDamStatus -> conversionService.convert(dailyDamStatus, DailyData.class))
//				.toList();
//
//		return conversionService.convert(dam, DamData.class)
//				.toBuilder()
//				.dailyData(dailyData)
//				.build();
//	}
//
//	private DamName mapDamName(String damName) {
//		try {
//			return DamName.valueOf(damName.toUpperCase().trim());
//		} catch (IllegalArgumentException e) {
//			return null;
//		}
//	}

	}
}
