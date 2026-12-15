package com.personal.bluegauge.restapi.controllers;

import com.personal.bluegauge.core.services.MockDamService;
import com.personal.bluegauge.core.services.MockDamService.DamMeasurement;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

import static com.personal.bluegauge.restapi.configuration.RestApiRoutes.DAMS;
import static com.personal.bluegauge.restapi.configuration.RestApiRoutes.DAMS_DATA;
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

    @GetMapping(DAMS_DATA)
    public List<Map<String, DamMeasurement>> getDamData(
            @RequestParam("dam") List<String> damCodes,
            @RequestParam("from") String from,
            @RequestParam("to") String to) {
        // The mock measurements are fixed for every requested date range.

		try {
			sleep(500);
	    } catch (InterruptedException e) {
			throw new RuntimeException(e);
		}
		return mockDamService.getDamData(damCodes);
    }
}
