package com.personal.bluegauge.converter;

import com.personal.bluegauge.base.Bulletin;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static com.personal.bluegauge.base.Bulletin.Trend.DOWN;
import static com.personal.bluegauge.base.Bulletin.Trend.OVERFLOW;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SqlExporterTest {
    private static final String INSERT = "INSERT INTO daily_dam_data (date, level, inflow, outflow, trend, dam_code) VALUES ";
    private static final LocalDate DATE = LocalDate.of(2025, 11, 14);

    @Test
    void resolvesTheNameAndExportsOverflowAndMeasurements() {
        Bulletin reading = new Bulletin(DATE, "Панчарево", 5_288_000, 2_276, 2_443, OVERFLOW);

        assertEquals(INSERT + "('2025-11-14', 5288000, 2276, 2443, 'OVERFLOW', 'PANC');", SqlExporter.toInsert(reading));
    }

    @Test
    void usesProvidedCodeAndPreservesMissingMeasurements() {
        Bulletin reading = new Bulletin(DATE, null, "ROKL", 16_512_000, null, null, DOWN);

        assertEquals(INSERT + "('2025-11-14', 16512000, NULL, NULL, 'DOWN', 'ROKL');", SqlExporter.toInsert(reading));
    }

    @Test
    void escapesApostrophesAndDistinguishesZeroFromSqlNull() {
        Bulletin reading = new Bulletin(DATE, null, "D'AM", null, null, 0, null);

        assertEquals(INSERT + "('2025-11-14', NULL, NULL, 0, NULL, 'D''AM');", SqlExporter.toInsert(reading));
    }

    @Test
    void rejectsAnUnmappedDamName() {
        Bulletin reading = new Bulletin(DATE, "Кокаляне", null, null, null, null);

        assertThrows(IllegalArgumentException.class, () -> SqlExporter.toInsert(reading));
    }
}
