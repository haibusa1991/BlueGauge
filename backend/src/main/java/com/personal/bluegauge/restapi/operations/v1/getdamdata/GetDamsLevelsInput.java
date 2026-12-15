package com.personal.bluegauge.restapi.operations.v1.getdamdata;

import com.personal.bluegauge.restapi.validation.annotations.ValidDateRange;
import com.personal.bluegauge.restapi.validation.annotations.ValidLocalDate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
@AllArgsConstructor
@ValidDateRange(startDateField = "startDate", endDateField = "endDate")
public class GetDamsLevelsInput {

	@NotEmpty
	private List<@NotBlank String> damNames;

	@NotNull
	@ValidLocalDate
	private String startDate;

	@NotNull
	@ValidLocalDate
	private String endDate;
}
