package com.personal.bluegauge.converter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DamCodeMapperTest {
    @ParameterizedTest
    @CsvSource({
            "Искър, ISKA",
            "Бели Искър, BEIS",
            "ГОЛЯМ БЕГЛИК – ШИРОКА ПОЛЯНА, GBSP",
            "Александър Стамболийс ки, ALST",
            "Георги Трайков (Цонево), GETR",
            "Калин - за рез.водоснабдяване, KALI"
    })
    void resolvesBulletinDamNames(String name, String code) {
        assertEquals(code, DamCodeMapper.codeFor(name));
    }

    @Test
    void rejectsMissingAmbiguousAndBlankNames() {
        assertEquals("No dam code for Кокаляне",
                assertThrows(IllegalArgumentException.class, () -> DamCodeMapper.codeFor("Кокаляне")).getMessage());
        assertEquals("Multiple dam codes for Бели: BEIS, BELO",
                assertThrows(IllegalArgumentException.class, () -> DamCodeMapper.codeFor("Бели")).getMessage());
        assertThrows(IllegalArgumentException.class, () -> DamCodeMapper.codeFor("Тич"));
        assertThrows(IllegalArgumentException.class, () -> DamCodeMapper.codeFor(" "));
    }
}
