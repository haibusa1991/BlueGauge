package com.personal.bluegauge.restapi.controllers;

import com.personal.bluegauge.core.services.DamService;
import com.personal.bluegauge.core.services.LatestDamData;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static com.personal.bluegauge.restapi.configuration.RestApiRoutes.*;

@RestController
@RequiredArgsConstructor
public class DamController {

	private final DamService damService;

	@GetMapping(DAMS)
	public List<String> getDams() {
		return damService.getDamCodes();
	}

	@GetMapping(LAST_DATA_UPDATE)
	public LocalDate getLastDataUpdate() {
		return damService.getLastDataUpdate();
	}

	@GetMapping(LATEST_DAM_DATA)
	public Map<String, LatestDamData> getLatestDamData(@RequestParam("dam") @Size(min = 1, max = 4) List<String> damCodes) {

		return damService.getLatestDamData(damCodes);
	}

	@GetMapping(HISTORICAL_DAM_DATA)
	public Map<String, Map<LocalDate, Double>> getHistoricalDamData(
			@RequestParam("dam") @Size(min = 1, max = 4) List<String> damCodes,
			@RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

		return damService.getHistoricalDamData(damCodes, from, to);
	}
}
