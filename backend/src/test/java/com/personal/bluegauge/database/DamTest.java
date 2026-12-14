package com.personal.bluegauge.database;

import com.personal.bluegauge.base.BaseDatabaseTest;
import com.personal.bluegauge.persistence.entities.DailyDamStatus;
import com.personal.bluegauge.persistence.entities.Dam;
import com.personal.bluegauge.persistence.enumeration.BasinCode;
import com.personal.bluegauge.persistence.enumeration.DamName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class DamTest extends BaseDatabaseTest {
    private static final BasinCode basinCode = BasinCode.BDDR;
    private static final DamName damName = DamName.AHELOY;
    private static final Integer totalVolume = 100000;
    private static final Integer deadVolume = 5000;

    @Test
    void savesDamSuccessfully() {
        Dam dam = Dam.builder()
                .basinCode(basinCode)
                .name(damName)
                .totalVolume(totalVolume)
                .deadVolume(deadVolume)
                .build();

        UUID damId = damRepository.save(dam).getId();
        damRepository.flush();

        Dam persisted = damRepository.findById(damId).get();

        assertNotNull(persisted.getId());
        assertEquals(basinCode, persisted.getBasinCode());
        assertEquals(damName, persisted.getName());
        assertEquals(totalVolume, persisted.getTotalVolume());
        assertEquals(deadVolume, persisted.getDeadVolume());
        assertTrue(persisted.getDailyDamsStatuses().isEmpty());
    }

    @ParameterizedTest
    @EnumSource(BasinCode.class)
    void supportsAllBasinCodes(BasinCode basinCode) {
        Dam dam = Dam.builder()
                .basinCode(basinCode)
                .name(damName)
                .totalVolume(totalVolume)
                .deadVolume(deadVolume)
                .build();

        assertDoesNotThrow(() -> {
                    damRepository.save(dam);
                    damRepository.flush();
                }
        );
    }

    @Test
    void failsWhenBasinCodeIsNull() {
        Dam dam = Dam.builder()
                .name(damName)
                .totalVolume(totalVolume)
                .deadVolume(deadVolume)
                .build();

        assertThrows(DataIntegrityViolationException.class, () -> {
                    damRepository.save(dam);
                    damRepository.flush();
                }
        );
    }

    @ParameterizedTest
    @EnumSource(DamName.class)
    void supportsAllDamNames(DamName damName) {
        Dam dam = Dam.builder()
                .basinCode(basinCode)
                .name(damName)
                .totalVolume(totalVolume)
                .deadVolume(deadVolume)
                .build();

        assertDoesNotThrow(() -> {
                    damRepository.save(dam);
                    damRepository.flush();
                }
        );
    }

    @Test
    void failsWhenDamNameIsNull() {
        Dam dam = Dam.builder()
                .basinCode(basinCode)
                .totalVolume(totalVolume)
                .deadVolume(deadVolume)
                .build();

        assertThrows(DataIntegrityViolationException.class, () -> {
            damRepository.save(dam);
            damRepository.flush();
        });
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void failsWhenTotalVolumeNotPositive(Integer invalidVolume) {
        Dam dam = Dam.builder()
                .basinCode(basinCode)
                .name(damName)
                .totalVolume(invalidVolume)
                .deadVolume(deadVolume)
                .build();

        assertThrows(DataIntegrityViolationException.class, () -> {
                    damRepository.save(dam);
                    damRepository.flush();
                }
        );
    }

    @Test
    void failsWhenTotalVolumeIsNull() {
        Dam dam = Dam.builder()
                .basinCode(basinCode)
                .name(damName)
                .deadVolume(deadVolume)
                .build();

        assertThrows(DataIntegrityViolationException.class, () -> {
            damRepository.save(dam);
            damRepository.flush();
        });
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void failsWhenDeadVolumeNotPositive(Integer invalidVolume) {
        Dam dam = Dam.builder()
                .basinCode(basinCode)
                .name(damName)
                .totalVolume(totalVolume)
                .deadVolume(invalidVolume)
                .build();

        assertThrows(DataIntegrityViolationException.class, () -> {
                    damRepository.save(dam);
                    damRepository.flush();
                }
        );
    }

    @Test
    void failsWhenDeadVolumeIsNull() {
        Dam dam = Dam.builder()
                .basinCode(basinCode)
                .name(damName)
                .totalVolume(totalVolume)
                .build();

        assertThrows(DataIntegrityViolationException.class, () -> {
            damRepository.save(dam);
            damRepository.flush();
        });
    }

    @Test
    void failsWhenDeadVolumeExceedsTotalVolume() {
        Dam dam = Dam.builder()
                .basinCode(basinCode)
                .name(damName)
                .totalVolume(10000)
                .deadVolume(20000)
                .build();

        assertThrows(DataIntegrityViolationException.class, () -> {
                    damRepository.save(dam);
                    damRepository.flush();
                }
        );
    }

    @Test
    void retrievesDailyDamStatus() {
        Dam dam = Dam
                .builder()
                .basinCode(basinCode)
                .name(damName)
                .totalVolume(totalVolume)
                .deadVolume(deadVolume)
                .build();

        DailyDamStatus status = DailyDamStatus
                .builder()
                .date(LocalDate.now())
                .level(1)
                .build();

        dam.addDailyDamStatus(status);

        UUID damId = damRepository.save(dam).getId();
        damRepository.flush();

        Dam persisted = damRepository.findById(damId).get();
        assertEquals(1, persisted.getDailyDamsStatuses().size());
    }
}
