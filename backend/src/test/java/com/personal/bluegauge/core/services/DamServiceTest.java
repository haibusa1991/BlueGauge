package com.personal.bluegauge.core.services;

import com.personal.bluegauge.application.BlueGaugeApplication;
import com.personal.bluegauge.core.datainserter.BulletinDataInserter;
import org.assertj.core.util.DoubleComparator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(classes = BlueGaugeApplication.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
class DamServiceTest {
    private static final DoubleComparator LEVEL_COMPARATOR = new DoubleComparator(0.000_001);

    @Autowired
    private DamService damService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private BulletinDataInserter bulletinDataInserter;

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

        Map<String, HistoricalDamData> data = damService.getDamData(List.of("ISKA", "OVCH"), from, to);

        assertThat(data).usingRecursiveComparison()
                .withComparatorForType(LEVEL_COMPARATOR, Double.class)
                .isEqualTo(Map.of(
                        "ISKA", new HistoricalDamData(77.827157, 4_230.0, 5_764.0, "DOWN",
                                509_964_000, 87_200_000, 655_252_000,
                                Map.of(from, 76.697667, intermediate, 77.382595, to, 77.746272)),
                        "OVCH", new HistoricalDamData(63.022802, null, null, "SIDE",
                                39_359_000, 31_025_000, 62_452_000,
                                Map.of(from, 65.752898, intermediate, 66.342151, to, 66.736053))
                ));
    }

    @Test
    void returnsSingleDayHistoryAndKeepsLatestReadingWhenHistoryIsEmpty() {
        LocalDate day = LocalDate.of(2026, 12, 23);

        Map<String, HistoricalDamData> data = damService.getDamData(List.of("DYAK", "OVCH", "UNKNOWN"), day, day);

        assertThat(data).usingRecursiveComparison()
                .withComparatorForType(LEVEL_COMPARATOR, Double.class)
                .isEqualTo(Map.of(
                        "DYAK", new HistoricalDamData(47.016949, 0.0, 291.0, "DOWN",
                                16_644_000, 8_000_000, 35_400_000,
                                Map.of(day, 47.016949)),
                        "OVCH", new HistoricalDamData(63.022802, null, null, "SIDE",
                                39_359_000, 31_025_000, 62_452_000, Map.of())
                ));
    }

    @Test
    @Transactional
    void capsCurrentAndHistoricalLevelsAtCapacityAndReturnsTheRecordedVolume() {
        LocalDate day = LocalDate.of(2026, 12, 24);
        int volumeAboveCapacity = 59_900_000;
        jdbcTemplate.update("INSERT INTO daily_dam_data (dam_code, date, level) VALUES (?, ?, ?)",
                "PCHE", day, volumeAboveCapacity);

        Map<String, HistoricalDamData> data = damService.getDamData(List.of("PCHE"), day, day);

        assertEquals(Map.of("PCHE", new HistoricalDamData(100.0, null, null, null,
                volumeAboveCapacity, 34_200_000, 54_200_000, Map.of(day, 100.0))), data);
    }
}
