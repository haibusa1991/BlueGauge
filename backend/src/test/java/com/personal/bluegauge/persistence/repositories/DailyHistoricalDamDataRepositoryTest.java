package com.personal.bluegauge.persistence.repositories;

import com.personal.bluegauge.application.BlueGaugeApplication;
import com.personal.bluegauge.core.datainserter.BulletinDataInserter;
import com.personal.bluegauge.persistence.entities.DailyDamData;
import com.personal.bluegauge.persistence.entities.Dam;
import com.personal.bluegauge.persistence.enumeration.DamCode;
import com.personal.bluegauge.persistence.enumeration.Trend;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(classes = BlueGaugeApplication.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
class DailyHistoricalDamDataRepositoryTest {

    private static final LocalDate DATE = LocalDate.of(2010, 10, 12);
    private static final LocalDate OTHER_DATE = DATE.plusDays(1);

    @Autowired
    private DailyDamDataRepository repository;
    @Autowired
    private DamRepository damRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private BulletinDataInserter bulletinDataInserter;

    private Dam iska;
    private Dam tich;

    @BeforeEach
    void loadDams() {
        iska = damRepository.findById(DamCode.ISKA).orElseThrow();
        tich = damRepository.findById(DamCode.TICH).orElseThrow();
    }

    @AfterEach
    void deleteTestReadings() {
        jdbcTemplate.update("DELETE FROM daily_dam_data WHERE date IN (?, ?)", DATE, OTHER_DATE);
    }

    @Test
    void insertsReplaysAndCorrectsAReadingWithoutChangingOtherKeys() {
        DailyDamData original = reading(DATE, iska, 100, 200, 300, Trend.UP);
        repository.upsertAll(List.of(original,
                reading(OTHER_DATE, iska, 400, null, null, null),
                reading(DATE, tich, 500, null, null, Trend.SIDE)));

        List<StoredReading> inserted = findReadings(DATE, DamCode.ISKA);
        assertThat(inserted).hasSize(1);
        UUID id = inserted.getFirst().id();
        assertThat(inserted).containsExactly(new StoredReading(id, 100, 200, 300, Trend.UP));
        List<StoredReading> otherDate = findReadings(OTHER_DATE, DamCode.ISKA);
        List<StoredReading> otherDam = findReadings(DATE, DamCode.TICH);
        assertThat(otherDate).hasSize(1);
        assertThat(otherDate.getFirst().trend()).isNull();
        assertThat(otherDam).hasSize(1);

        repository.upsertAll(List.of(original));
        assertThat(findReadings(DATE, DamCode.ISKA)).isEqualTo(inserted);

        repository.upsertAll(List.of(reading(DATE, iska, 150, null, 0, null)));
        assertThat(findReadings(DATE, DamCode.ISKA))
                .containsExactly(new StoredReading(id, 150, null, 0, null));
        assertThat(findReadings(OTHER_DATE, DamCode.ISKA)).isEqualTo(otherDate);
        assertThat(findReadings(DATE, DamCode.TICH)).isEqualTo(otherDam);
    }

    @ParameterizedTest
    @CsvSource(value = {"NULL, 23502", "-1, 23514"}, nullValues = "NULL")
    void rollsBackTheBatchWhenALaterReadingHasAnInvalidLevel(Integer invalidLevel, String sqlState) {
        DailyDamData valid = reading(DATE, iska, 100, null, null, Trend.UP);
        DailyDamData invalid = reading(DATE, tich, invalidLevel, null, null, Trend.DOWN);

        assertThatThrownBy(() -> repository.upsertAll(List.of(valid, invalid)))
                .isInstanceOf(DataIntegrityViolationException.class)
                .rootCause()
                .isInstanceOfSatisfying(SQLException.class,
                        cause -> assertThat(cause.getSQLState()).isEqualTo(sqlState));

        assertThat(findReadings(DATE, DamCode.ISKA)).isEmpty();
        assertThat(findReadings(DATE, DamCode.TICH)).isEmpty();
    }

    @Test
    void concurrentWritesLeaveOneCompleteReading() throws Exception {
        DailyDamData first = reading(DATE, iska, 100, 200, 300, Trend.UP);
        DailyDamData second = reading(DATE, iska, 150, null, 0, Trend.DOWN);
        CyclicBarrier start = new CyclicBarrier(2);

        try (var executor = Executors.newFixedThreadPool(2)) {
            var firstWrite = executor.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                repository.upsertAll(List.of(first));
                return null;
            });
            var secondWrite = executor.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                repository.upsertAll(List.of(second));
                return null;
            });
            firstWrite.get(10, TimeUnit.SECONDS);
            secondWrite.get(10, TimeUnit.SECONDS);
        }

        List<StoredReading> readings = findReadings(DATE, DamCode.ISKA);
        assertThat(readings).hasSize(1);
        StoredReading stored = readings.getFirst();
        assertThat(stored).isIn(
                new StoredReading(stored.id(), 100, 200, 300, Trend.UP),
                new StoredReading(stored.id(), 150, null, 0, Trend.DOWN));
    }

    private DailyDamData reading(LocalDate date, Dam dam, Integer level, Integer inflow, Integer outflow, Trend trend) {
        return DailyDamData.builder().date(date).dam(dam).level(level)
                .inflow(inflow).outflow(outflow).trend(trend).build();
    }

    private List<StoredReading> findReadings(LocalDate date, DamCode damCode) {
        return jdbcTemplate.query("""
                SELECT id, level, inflow, outflow, trend FROM daily_dam_data WHERE date = ? AND dam_code = ?
                """, (row, index) -> {
            String trend = row.getString("trend");
            return new StoredReading(row.getObject("id", UUID.class), row.getInt("level"),
                    row.getObject("inflow", Integer.class), row.getObject("outflow", Integer.class),
                    trend == null ? null : Trend.valueOf(trend));
        }, date, damCode.name());
    }

    private record StoredReading(UUID id, int level, Integer inflow, Integer outflow, Trend trend) {
    }
}
