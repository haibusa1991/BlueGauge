package com.personal.bluegauge.doc;

import com.personal.bluegauge.DocBulletinProcessor;
import com.personal.bluegauge.base.Bulletin;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;

import static com.personal.bluegauge.base.Bulletin.Trend.DOWN;
import static com.personal.bluegauge.base.Bulletin.Trend.OVERFLOW;
import static com.personal.bluegauge.base.Bulletin.Trend.SIDE;
import static com.personal.bluegauge.base.Bulletin.Trend.UP;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocBulletinProcessorTest {
    private static final String FILENAME = "14112025_Bulletin_Daily.doc";
    private static final LocalDate DATE = LocalDate.of(2025, 11, 14);

    private final DocBulletinProcessor processor = new DocBulletinProcessor();

    @Test
    void preservesTableOrderAndUsesMappedCodesAndFilenameDate() throws IOException {
        List<Bulletin> readings = read();

        assertEquals(List.of(
                "ISKA", "BEIS", "SRBA", "HRSM", "YOVK", "TICH", "KAMC", "YAPO", "ASEN", "BORO", "STUD", "DYAK",
                "KALI", "KARA", "OGNY", "PORO", "AHEL", "PANC", "YAST", "KULA", "RABI", "OGOS", "SOPO", "GODA",
                "BELO", "SAED", "GETR", "ZHRE", "MASH", "DOML", "PYAS", "TOPO", "TRAK", "PCHE", "ALST", "KOPR",
                "BECH", "BELM", "CHAI", "GBSP", "GOBE", "SHPO", "BEGL", "TOCH", "BATA", "DOSP", "TSKA", "VACH",
                "KRIC", "KARD", "STKL", "IVAY", "ROKL"), readings.stream().map(Bulletin::damCode).toList());
        assertTrue(readings.stream().allMatch(reading -> DATE.equals(reading.date()) && reading.damName() == null));
        assertEquals(new Bulletin(DATE, null, "ISKA", 523_295_000, 6_779, 3_675, UP), readings.getFirst());
        assertThrows(UnsupportedOperationException.class, () -> readings.add(readings.getFirst()));
    }

    @Test
    void keepsMergedAndBlankFlowsWithTheirOwnTrends() throws IOException {
        List<Bulletin> readings = read();

        assertReading(readings, new Bulletin(DATE, null, "KALI", 871_000, null, null, DOWN));
        assertReading(readings, new Bulletin(DATE, null, "KARA", 1_651_000, null, null, UP));
        assertReading(readings, new Bulletin(DATE, null, "BELM", 87_554_000, null, null, UP));
        assertReading(readings, new Bulletin(DATE, null, "BECH", 91_993_000, 6_829, 4_033, null));
        assertEquals(new Bulletin(DATE, null, "ROKL", 16_512_000, null, null, DOWN), readings.getLast());
    }

    @Test
    void preservesZeroSmallFlowsSteadyTrendAndOverflow() throws IOException {
        List<Bulletin> readings = read();

        assertReading(readings, new Bulletin(DATE, null, "PORO", 2_832_000, 127, 0, UP));
        assertReading(readings, new Bulletin(DATE, null, "BEGL", 1_012_000, 63, 6, UP));
        assertReading(readings, new Bulletin(DATE, null, "OGNY", 16_502_000, 170, 170, SIDE));
        assertReading(readings, new Bulletin(DATE, null, "PANC", 5_288_000, 2_276, 2_443, OVERFLOW));
    }

    @Test
    void rejectsTruncatedWordDocuments() throws IOException {
        try (InputStream source = fixture()) {
            InputStream truncated = new ByteArrayInputStream(source.readNBytes(16));
            assertThrows(IllegalArgumentException.class, () -> processor.process(FILENAME, truncated));
        }
    }

    @Test
    void leavesTheCallersStreamOpen() throws IOException {
        try (var document = new FilterInputStream(fixture()) {
            boolean closed;

            @Override
            public void close() throws IOException {
                closed = true;
                super.close();
            }
        }) {
            processor.process(FILENAME, document);
            assertFalse(document.closed);
        }
    }

    private List<Bulletin> read() throws IOException {
        try (InputStream document = fixture()) {
            return processor.process(FILENAME, document);
        }
    }

    private static InputStream fixture() {
        // The real 14 November 2025 bulletin tables, with images and other content removed.
        InputStream document = DocBulletinProcessorTest.class.getResourceAsStream("/bulletins/" + FILENAME);
        assertNotNull(document, "Missing bulletin fixture " + FILENAME);
        return document;
    }

    private static void assertReading(List<Bulletin> readings, Bulletin expected) {
        Bulletin actual = readings.stream()
                .filter(row -> row.damCode().equals(expected.damCode()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing dam: " + expected.damCode()));
        assertEquals(expected, actual);
    }
}
