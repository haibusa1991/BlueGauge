package com.personal.bluegauge.restapi.controllers;

import com.personal.bluegauge.core.services.MockDamService;
import com.personal.bluegauge.core.services.MockDamService.DamData;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static com.personal.bluegauge.restapi.configuration.RestApiRoutes.DAMS;
import static com.personal.bluegauge.restapi.configuration.RestApiRoutes.DAMS_DATA;
import static com.personal.bluegauge.restapi.configuration.RestApiRoutes.DAMS_UPDATE;
import static java.lang.Thread.sleep;

@RestController
@RequiredArgsConstructor
public class MockDamController {

    private final MockDamService mockDamService;

    @GetMapping(DAMS)
    public List<String> getDams() {
		try {
			sleep(500);
	    } catch (InterruptedException e) {
			throw new RuntimeException(e);
		}
		return mockDamService.getDamCodes();
    }

    @GetMapping(DAMS_UPDATE)
    public Map<String, LocalDate> getLastUpdate() {
        return Map.of("lastUpdate", LocalDate.now(ZoneId.of("Europe/Sofia")));
    }

    @GetMapping(DAMS_DATA)
    public List<Map<String, DamData>> getDamData(
            @RequestParam("dam") List<String> damCodes,
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
		try {
			sleep(500);
	    } catch (InterruptedException e) {
			throw new RuntimeException(e);
		}
		return mockDamService.getDamData(damCodes, from, to);
    }
}
