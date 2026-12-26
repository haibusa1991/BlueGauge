package com.personal.bluegauge.pdf;

import com.personal.bluegauge.PdfBulletinProcessor;
import com.personal.bluegauge.base.Bulletin;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import static com.personal.bluegauge.base.Bulletin.Trend.DOWN;
import static com.personal.bluegauge.base.Bulletin.Trend.OVERFLOW;
import static com.personal.bluegauge.base.Bulletin.Trend.SIDE;
import static com.personal.bluegauge.base.Bulletin.Trend.UP;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PdfBulletinProcessorTest {
    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("ddMMuuuu", Locale.ROOT);
    private static final LocalDate MAY_2020 = LocalDate.of(2020, 5, 21);
    private static final LocalDate JUNE_2021 = LocalDate.of(2021, 6, 14);
    private static final LocalDate NOVEMBER_2025 = LocalDate.of(2025, 11, 12);

    private final PdfBulletinProcessor processor = new PdfBulletinProcessor();

    @Test
    void preservesTableOrderAndFilenameDate() throws IOException {
        List<Bulletin> readings = read(MAY_2020);

        assertEquals(54, readings.size());
        assertEquals(new Bulletin(MAY_2020, "Искър", 531_097_000, 31_916, 8_727, UP), readings.getFirst());
        assertEquals("Розов кладенец", readings.getLast().damName());
        assertTrue(readings.stream().allMatch(row -> MAY_2020.equals(row.date())));
        assertThrows(UnsupportedOperationException.class, readings::clear);
    }

    @Test
    void distinguishesSubUnitFlowZeroAndBlankCells() throws IOException {
        List<Bulletin> readings = read(MAY_2020);

        assertReading(readings, new Bulletin(MAY_2020, "Беглика", 861_000, 205, 0, DOWN));
        assertReading(readings, new Bulletin(MAY_2020, "Голям Беглик", 56_143_000, null, null, UP));
        assertReading(readings, new Bulletin(MAY_2020, "Кула", 8_592_000, 40, 40, SIDE));
    }

    @Test
    void includesUnnumberedReadingsAndSkipsSectionHeadings() throws IOException {
        List<Bulletin> readings = read(MAY_2020);

        assertReading(readings, new Bulletin(MAY_2020, "Белмекен-Чаира", 125_478_000, 25_616, 12_954, UP));
        assertReading(readings, new Bulletin(MAY_2020, "Голям Беглик-Широка поляна", 77_314_000, 2_980, 798, UP));
        assertFalse(readings.stream().anyMatch(row -> List.of("Баташки водносилов път", "Каскада Арда",
                "Каскада Доспат-Въча").contains(row.damName())));
    }

    @Test
    void completesCompoundDamNameAcrossPages() throws IOException {
        LocalDate date = LocalDate.of(2020, 6, 8);
        List<Bulletin> readings = read(date);

        assertEquals(54, readings.size());
        assertReading(readings, new Bulletin(date, "Голям Беглик-Широка поляна", 79_058_000, 4_499, 5_018, DOWN));
        assertReading(readings, new Bulletin(date, "Голям Беглик", 56_775_000, null, null, DOWN));
    }

    @Test
    void recognizesRowsWithWrappedBasinCodes() throws IOException {
        LocalDate date = LocalDate.of(2020, 8, 26);
        List<Bulletin> readings = read(date);

        assertEquals(54, readings.size());
        assertReading(readings, new Bulletin(date, "Асеновец", 10_246_000, 162, 301, DOWN));
        assertReading(readings, new Bulletin(date, "Белмекен-Чаира", 127_481_000, 2_468, 5_015, DOWN));
        assertReading(readings, new Bulletin(date, "Голям Беглик-Широка поляна", 76_710_000, 1_829, 5_492, DOWN));
        assertEquals(new Bulletin(date, "Розов кладенец", 18_492_000, null, null, DOWN), readings.getLast());
    }

    @Test
    void recognizesRowsWithTheBasinCodeSplitAfterThreeLetters() throws IOException {
        LocalDate date = LocalDate.of(2021, 8, 19);
        List<Bulletin> readings = read(date);

        assertEquals(54, readings.size());
        assertReading(readings, new Bulletin(date, "Асеновец", 25_370_000, 58, 868, DOWN));
        assertReading(readings, new Bulletin(date, "Белмекен-Чаира", 126_263_000, 2_882, 5_579, null));
        assertReading(readings, new Bulletin(date, "Студен кладенец", 218_016_000, 44_454, 29_629, UP));
        assertEquals(new Bulletin(date, "Розов кладенец", 18_348_000, null, null, DOWN), readings.getLast());
    }

    @Test
    void joinsMeasurementColumnsSpreadAcrossSeveralLines() throws IOException {
        LocalDate date = LocalDate.of(2020, 5, 19);
        List<Bulletin> readings = read(date);

        assertEquals(54, readings.size());
        assertReading(readings, new Bulletin(date, "Среченска бара", 15_360_000, 451, 451, SIDE));
        assertReading(readings, new Bulletin(date, "Белмекен-Чаира", 122_954_000, 29_357, 10_040, UP));
        assertReading(readings, new Bulletin(date, "Розов кладенец", 18_960_000, null, null, DOWN));
    }

    @Test
    void separatesSectionHeadingFromTheFollowingWrappedRowNumber() throws IOException {
        LocalDate date = LocalDate.of(2021, 12, 13);
        List<Bulletin> readings = read(date);

        assertEquals(54, readings.size());
        assertFalse(readings.stream().anyMatch(row -> row.damName().equals("Каскада Доспат-Въча")));
        assertReading(readings, new Bulletin(date, "Доспат", 344_649_000, 68_177, 305, UP));
    }

    @Test
    void prefersTheTrendPrintedInTheDamRow() throws IOException {
        LocalDate date = LocalDate.of(2020, 6, 16);
        List<Bulletin> readings = read(date);

        assertReading(readings, new Bulletin(date, "Ястребино", 17_414_000, 810, 579, UP));
        assertReading(readings, new Bulletin(date, "Ахелой", 2_462_000, 32, 32, SIDE));
    }

    @Test
    void retainsTrendAfterMultilineDailyDataNotice() throws IOException {
        LocalDate date = LocalDate.of(2021, 3, 4);

        assertReading(read(date), new Bulletin(date, "Розов кладенец", 18_816_000, null, null, UP));
    }

    @Test
    void readsTableStartingOnPageThreeAndDecimalPoints() throws IOException {
        List<Bulletin> readings = read(JUNE_2021);

        assertEquals(54, readings.size());
        assertEquals(new Bulletin(JUNE_2021, "Искър", 578_681_000, 26_276, 13_312, UP), readings.getFirst());
        assertReading(readings, new Bulletin(JUNE_2021, "Беглика", 936_000, 469, 6, UP));
    }

    @Test
    void joinsWrappedNamesAndMeasurementsAfterTheBasinCode() throws IOException {
        LocalDate date = LocalDate.of(2021, 5, 12);
        List<Bulletin> readings = read(date);

        assertEquals(54, readings.size());
        assertReading(readings, new Bulletin(date, "Георги Трайков (Цонево)", 185_258_000, 1_709, 1_709, SIDE));
        assertReading(readings, new Bulletin(date, "Александър Стамболийски", 197_323_000, 6_876, 10_649, DOWN));
        assertReading(readings, new Bulletin(date, "Голям Беглик-Широка поляна", 76_082_000, 8_862, 7_589, null));
        assertFalse(readings.stream().anyMatch(row -> row.damName().equals("Баташки водносилов път")));
    }

    @Test
    void retainsTrendAfterWrappedFlowNotice() throws IOException {
        LocalDate date = LocalDate.of(2021, 7, 21);
        List<Bulletin> readings = read(date);

        assertReading(readings, new Bulletin(date, "Калин", 848_000, null, null, DOWN));
        assertReading(readings, new Bulletin(date, "Карагьол", 2_125_000, null, null, SIDE));
    }

    @Test
    void keepsReadingWhenDailyDataWasNotReceived() throws IOException {
        LocalDate date = LocalDate.of(2022, 8, 16);
        List<Bulletin> readings = read(date);

        assertEquals(54, readings.size());
        assertReading(readings, new Bulletin(date, "Йовковци", null, null, null, null));
    }

    @Test
    void rejoinsSplitVolumeDigitsAndKeepsTheRemainingColumns() throws IOException {
        LocalDate date = LocalDate.of(2021, 7, 22);
        List<Bulletin> readings = read(date);

        assertEquals(54, readings.size());
        assertReading(readings, new Bulletin(date, "Искър", 555_493_000, 891, 15_235, DOWN));
        assertReading(readings, new Bulletin(date, "Александър Стамболийски", 178_755_000, 1_771, 11_000, DOWN));
        assertReading(readings, new Bulletin(date, "Белмекен-Чаира", 137_467_000, 1_466, 4_140, null));
        assertReading(readings, new Bulletin(date, "Калин", 848_000, null, null, SIDE));
    }

    @Test
    void rejoinsSplitTotalCapacityBeforeReadingThePresentVolume() throws IOException {
        LocalDate date = LocalDate.of(2020, 7, 17);
        List<Bulletin> readings = read(date);

        assertEquals(54, readings.size());
        assertEquals(new Bulletin(date, "Искър", 555_218_000, 2_511, 19_858, DOWN), readings.getFirst());
        assertReading(readings, new Bulletin(date, "Тича", 153_799_000, 8, 2_369, DOWN));
    }

    @Test
    void rejoinsLastLetterOfWrappedDamName() throws IOException {
        LocalDate date = LocalDate.of(2020, 9, 24);

        assertReading(read(date), new Bulletin(date, "Александър Стамболийски", 115_617_000, 177, 2_368, DOWN));
    }

    @Test
    void retainsUnavailableReadingWhenRowNumberIsSplitIntoDigits() throws IOException {
        LocalDate date = LocalDate.of(2021, 12, 7);
        List<Bulletin> readings = read(date);

        assertEquals(54, readings.size());
        assertReading(readings, new Bulletin(date, "Кокаляне", null, null, null, null));
        assertReading(readings, new Bulletin(date, "Огняново", 16_966_000, 561, 260, UP));
    }

    @Test
    void retainsTrendWhenBothFlowLabelsAreOnTheNoticeContinuation() throws IOException {
        LocalDate date = LocalDate.of(2020, 6, 23);
        List<Bulletin> readings = read(date);

        assertReading(readings, new Bulletin(date, "Калин", 806_000, null, null, UP));
        assertReading(readings, new Bulletin(date, "Овчарица", 42_660_000, null, null, DOWN));
    }

    @Test
    void keepsReadingWhenDailyDataDidNotArrive() throws IOException {
        LocalDate date = LocalDate.of(2023, 12, 4);
        List<Bulletin> readings = read(date);

        assertEquals(54, readings.size());
        assertReading(readings, new Bulletin(date, "Йовковци", null, null, null, null));
    }

    @Test
    void retainsMergedNoticeRowsAndTheirIndividualTrends() throws IOException {
        List<Bulletin> readings = read(MAY_2020);

        assertReading(readings, new Bulletin(MAY_2020, "Калин", 775_000, null, null, UP));
        assertReading(readings, new Bulletin(MAY_2020, "Карагьол", 1_256_000, null, null, UP));
        assertReading(readings, new Bulletin(MAY_2020, "Овчарица", 42_230_000, null, null, UP));
        assertReading(readings, new Bulletin(MAY_2020, "Розов кладенец", 18_816_000, null, null, DOWN));
    }

    @Test
    void retainsMissingReadingsAndDistinguishesMissingTrendFromOverflow() throws IOException {
        List<Bulletin> readings = read(NOVEMBER_2025);

        assertReading(readings, new Bulletin(NOVEMBER_2025, "Кокаляне", null, null, null, null));
        assertReading(readings, new Bulletin(NOVEMBER_2025, "Белмекен-Чаира", 91_574_000, 10_778, 453, null));
        assertReading(readings, new Bulletin(NOVEMBER_2025, "Панчарево", 5_421_000, 2_345, 2_896, OVERFLOW));
        assertReading(readings, new Bulletin(NOVEMBER_2025, "Розов кладенец", 16_656_000, null, null, DOWN));
    }

    @Test
    void keepsAliasesAndOmitsReserveWaterSupplyAnnotations() throws IOException {
        List<Bulletin> readings = read(NOVEMBER_2025);

        assertReading(readings, new Bulletin(NOVEMBER_2025, "Георги Трайков (Цонево)", 100_538_000, 995, 995, SIDE));
        assertReading(readings, new Bulletin(NOVEMBER_2025, "Калин", 888_000, null, null, UP));
        assertReading(readings, new Bulletin(NOVEMBER_2025, "Карагьол", 1_648_000, null, null, UP));
        assertReading(readings, new Bulletin(NOVEMBER_2025, "Огняново", 16_489_000, 471, 170, UP));
    }

    @Test
    void rejectsInvalidFilenamesForARealDocument() throws IOException {
        try (InputStream document = source(MAY_2020)) {
            assertThrows(IllegalArgumentException.class,
                    () -> processor.process("3105202x_Bulletin_Daily.pdf", document));
            assertThrows(IllegalArgumentException.class,
                    () -> processor.process("31022020_Bulletin_Daily.pdf", document));
        }
    }

    @Test
    void rejectsTruncatedRealDocument() throws IOException {
        try (InputStream document = source(MAY_2020)) {
            InputStream truncated = new ByteArrayInputStream(document.readNBytes(16));
            assertThrows(IllegalArgumentException.class,
                    () -> processor.process(filename(MAY_2020), truncated));
        }
    }

    @Test
    void leavesTheCallersStreamOpen() throws IOException {
        try (InputStream file = source(MAY_2020);
             var document = new FilterInputStream(file) {
                 boolean closed;

                 @Override
                 public void close() throws IOException {
                     closed = true;
                     super.close();
                 }
             }) {
            processor.process(filename(MAY_2020), document);
            assertFalse(document.closed);
        }
    }

    private List<Bulletin> read(LocalDate date) throws IOException {
        try (InputStream document = source(date)) {
            return processor.process(filename(date), document);
        }
    }

    private static InputStream source(LocalDate date) {
        // The excerpts retain the original page numbers and PDF text for pages 3 through 7.
        String resource = "/bulletins/" + filename(date);
        InputStream document = PdfBulletinProcessorTest.class.getResourceAsStream(resource);
        assertNotNull(document, "Missing bulletin fixture " + resource);
        return document;
    }

    private static String filename(LocalDate date) {
        return date.format(FILE_DATE) + "_Bulletin_Daily.pdf";
    }

    private static void assertReading(List<Bulletin> readings, Bulletin expected) {
        Bulletin actual = readings.stream()
                .filter(row -> row.damName().equals(expected.damName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing dam: " + expected.damName()));
        assertEquals(expected, actual);
    }
}
