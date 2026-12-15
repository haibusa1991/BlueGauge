package com.personal.bluegauge.database;

import com.personal.bluegauge.base.BaseDatabaseTest;
import com.personal.bluegauge.persistence.entities.DailyDamStatus;
import com.personal.bluegauge.persistence.entities.Dam;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class DailyDamStatusTest extends BaseDatabaseTest {
    private static final LocalDate date = LocalDate.now();
    private static final Integer level = 125;
    private static final Integer inflow = 50;
    private static final Integer outflow = 30;

    @Test
    void savesStatusCorrectly() {
        DailyDamStatus status = DailyDamStatus
                .builder()
                .date(date)
                .level(level)
                .inflow(inflow)
                .outflow(outflow)
                .build();

        assertDoesNotThrow(() -> {
            dailyDamStatusRepository.save(status);
            dailyDamStatusRepository.flush();
        });

        DailyDamStatus persisted = dailyDamStatusRepository.findById(status.getId()).get();
        assertEquals(date, persisted.getDate());
        assertEquals(level, persisted.getLevel());
        assertEquals(inflow, persisted.getInflow());
        assertEquals(outflow, persisted.getOutflow());
    }

    @Test
    void failsWhenDateIsNull() {
        DailyDamStatus status = DailyDamStatus
                .builder()
                .level(level)
                .inflow(inflow)
                .outflow(outflow)
                .build();

        assertThrows(DataIntegrityViolationException.class, () -> {
            dailyDamStatusRepository.save(status);
            dailyDamStatusRepository.flush();
        });
    }

    @Test
    void failsWhenLevelIsNull() {
        DailyDamStatus status = DailyDamStatus
                .builder()
                .date(date)
                .inflow(inflow)
                .outflow(outflow)
                .build();

        assertThrows(DataIntegrityViolationException.class, () -> {
            dailyDamStatusRepository.save(status);
            dailyDamStatusRepository.flush();
        });
    }

    @Test
    void failsWhenLevelIsNegative() {
        DailyDamStatus status = DailyDamStatus
                .builder()
                .date(date)
                .level(-10)
                .inflow(inflow)
                .outflow(outflow)
                .build();

        assertThrows(DataIntegrityViolationException.class, () -> {
            dailyDamStatusRepository.save(status);
            dailyDamStatusRepository.flush();
        });
    }

    @Test
    void passesWhenLevelIsZero() {
        DailyDamStatus status = DailyDamStatus
                .builder()
                .date(date)
                .level(0)
                .inflow(inflow)
                .outflow(outflow)
                .build();

        assertDoesNotThrow(() -> {
            dailyDamStatusRepository.save(status);
            dailyDamStatusRepository.flush();
        });
    }

    @Test
    void allowsNullInflowAndOutflow() {
        DailyDamStatus status = DailyDamStatus
                .builder()
                .date(date)
                .level(level)
                .build();

        assertDoesNotThrow(() -> {
            dailyDamStatusRepository.save(status);
            dailyDamStatusRepository.flush();
        });

        DailyDamStatus persisted = dailyDamStatusRepository.findById(status.getId()).get();
        assertNull(persisted.getInflow());
        assertNull(persisted.getOutflow());
    }

    @Test
    void failsWhenInflowIsNegative() {
        DailyDamStatus status = DailyDamStatus
                .builder()
                .date(date)
                .level(level)
                .inflow(-5)
                .outflow(outflow)
                .build();

        assertThrows(DataIntegrityViolationException.class, () -> {
            dailyDamStatusRepository.save(status);
            dailyDamStatusRepository.flush();
        });
    }

    @Test
    void passesWhenInflowIsZero() {
        DailyDamStatus status = DailyDamStatus
                .builder()
                .date(date)
                .level(level)
                .inflow(0)
                .outflow(outflow)
                .build();

        assertDoesNotThrow(() -> {
            dailyDamStatusRepository.save(status);
            dailyDamStatusRepository.flush();
        });
    }

    @Test
    void failsWhenOutflowIsNegative() {
        DailyDamStatus status = DailyDamStatus
                .builder()
                .date(date)
                .level(level)
                .inflow(inflow)
                .outflow(-3)
                .build();

        assertThrows(DataIntegrityViolationException.class, () -> {
            dailyDamStatusRepository.save(status);
            dailyDamStatusRepository.flush();
        });
    }

    @Test
    void passesWhenOutflowIsZero() {
        DailyDamStatus status = DailyDamStatus
                .builder()
                .date(date)
                .level(level)
                .inflow(inflow)
                .outflow(0)
                .build();

        assertDoesNotThrow(() -> {
            dailyDamStatusRepository.save(status);
            dailyDamStatusRepository.flush();
        });
    }

    @Test
    void deletesCascadeWhenDamDeleted() {
        Dam dam = damRepository.findAll().getFirst();

        DailyDamStatus status = DailyDamStatus
                .builder()
                .date(date)
                .level(level)
                .inflow(inflow)
                .outflow(outflow)
                .build();

        dam.addDailyDamStatus(status);

        damRepository.save(dam);

        assertFalse(dam.getDailyDamsStatuses().isEmpty());
        assertEquals(1, dailyDamStatusRepository.count());

        damRepository.delete(dam);
        damRepository.flush();

        assertEquals(0, dailyDamStatusRepository.count());
    }
}
