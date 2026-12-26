package com.personal.bluegauge.core.services;

import com.personal.bluegauge.application.BlueGaugeApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(classes = BlueGaugeApplication.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
class DamServiceTest {
    @Autowired
    private DamService damService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void returnsMostRecentReadingDate() {
        assertEquals(LocalDate.of(2026, 12, 23), damService.getLastDataUpdate());
    }

    @Test
    void returnsAllStoredDamCodesAsStrings() {
        List<String> storedCodes = jdbcTemplate.queryForList("SELECT code FROM dams", String.class);

        assertThat(damService.getDamCodes()).containsExactlyInAnyOrderElementsOf(storedCodes);
    }

    @Test
    void returnsLatestReadingPerDamAndHistoryWithinInclusiveRange() {
        LocalDate from = LocalDate.of(2020, 5, 4);
        LocalDate to = LocalDate.of(2020, 5, 11);
        LocalDate intermediate = LocalDate.of(2020, 5, 8);

        Map<String, DamData> data = damService.getDamData(List.of("ISKA", "OVCH"), from, to);

        assertEquals(Map.of(
                "ISKA", new DamData(509_964_000.0, 4_230.0, 5_764.0, "DOWN",
                        Map.of(from, 502_563_000.0, intermediate, 507_051_000.0, to, 509_434_000.0)),
                "OVCH", new DamData(39_359_000.0, null, null, "SIDE",
                        Map.of(from, 41_064_000.0, intermediate, 41_432_000.0, to, 41_678_000.0))
        ), data);
    }

    @Test
    void returnsSingleDayHistoryAndKeepsLatestReadingWhenHistoryIsEmpty() {
        LocalDate day = LocalDate.of(2026, 12, 23);

        Map<String, DamData> data = damService.getDamData(List.of("DYAK", "OVCH", "UNKNOWN"), day, day);

        assertEquals(Map.of(
                "DYAK", new DamData(16_644_000.0, 0.0, 291.0, "DOWN", Map.of(day, 16_644_000.0)),
                "OVCH", new DamData(39_359_000.0, null, null, "SIDE", Map.of())
        ), data);
    }
}
