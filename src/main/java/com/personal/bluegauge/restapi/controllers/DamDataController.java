package com.personal.bluegauge.restapi.controllers;

import com.personal.bluegauge.core.services.DamService;
import com.personal.bluegauge.restapi.errorhandler.InputValidator;
import com.personal.bluegauge.restapi.operations.v1.getdamdata.GetDamsLevelsInput;
import com.personal.bluegauge.restapi.operations.v1.getdamdata.GetDamsLevelsResult;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

import static com.personal.bluegauge.restapi.configuration.RestApiRoutes.DAM;

@RestController
@RequiredArgsConstructor
public class DamDataController {
	private final InputValidator validator;

	private final DamService damService;

	@GetMapping(DAM)
	public ResponseEntity<GetDamsLevelsResult> getDam(
			@RequestParam("damName") List<String> damNames,
			@RequestParam(value = "startDate") String startDate,
			@RequestParam("endDate") String endDate) {

		GetDamsLevelsInput input = GetDamsLevelsInput
				.builder()
				.damNames(damNames)
				.startDate(startDate)
				.endDate(endDate)
				.build();

		validator.validate(input);

		return ResponseEntity.ok(damService.getDamsLevels(input));
	}
}
