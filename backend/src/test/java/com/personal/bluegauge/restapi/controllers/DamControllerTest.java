package com.personal.bluegauge.restapi.controllers;

import com.personal.bluegauge.core.services.DamService;
import com.personal.bluegauge.core.services.LatestDamData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DamController.class)
@ContextConfiguration(classes = DamController.class)
class DamControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DamService damService;

    @Test
    void returnsLatestReadingsWithLocationsKeyedByKnownDamCodes() throws Exception {
        when(damService.getLatestDamData(List.of("ISKA", "UNKNOWN")))
                .thenReturn(Map.of("ISKA", new LatestDamData(75.0, null, 0.0, "SIDE",
                        450_000_000, 87_200_000, 600_000_000, "42.46921627193224,23.57425689666039")));

        mockMvc.perform(get("/api/v1/dams/latest-data").queryParam("dam", "ISKA", "UNKNOWN"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "ISKA": {
                            "currentLevel": 75.0,
                            "currentInflow": null,
                            "currentOutflow": 0.0,
                            "currentTrend": "SIDE",
                            "currentVolume": 450000000,
                            "deadVolume": 87200000,
                            "totalVolume": 600000000,
                            "location": "42.46921627193224,23.57425689666039"
                          }
                        }
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void returnsNullLocationWhenTheDamHasNoCoordinates() throws Exception {
        when(damService.getLatestDamData(List.of("ISKA")))
                .thenReturn(Map.of("ISKA", new LatestDamData(75.0, null, 0.0, "SIDE",
                        450_000_000, 87_200_000, 600_000_000, null)));

        mockMvc.perform(get("/api/v1/dams/latest-data").queryParam("dam", "ISKA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ISKA.location").value(nullValue()));
    }

    @Test
    void returnsHistoricalLevelsAsDateKeyedMaps() throws Exception {
        LocalDate from = LocalDate.of(2020, 5, 4);
        LocalDate to = LocalDate.of(2020, 5, 11);
        when(damService.getHistoricalDamData(List.of("ISKA", "UNKNOWN"), from, to))
                .thenReturn(Map.of("ISKA", Map.of(from, 76.7, to, 77.75), "UNKNOWN", Map.of()));

        mockMvc.perform(get("/api/v1/dams/historical-data")
                        .queryParam("dam", "ISKA", "UNKNOWN")
                        .queryParam("from", from.toString())
                        .queryParam("to", to.toString()))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "ISKA": {"2020-05-04": 76.7, "2020-05-11": 77.75},
                          "UNKNOWN": {}
                        }
                        """, JsonCompareMode.STRICT));
    }

    @ParameterizedTest
    @ValueSource(strings = {"from", "to"})
    void rejectsHistoricalRequestsWithoutBothDateBounds(String suppliedDateParam) throws Exception {
        mockMvc.perform(get("/api/v1/dams/historical-data")
                        .queryParam("dam", "ISKA")
                        .queryParam(suppliedDateParam, "2020-05-04"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(damService);
    }
}
