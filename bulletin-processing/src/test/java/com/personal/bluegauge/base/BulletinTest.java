package com.personal.bluegauge.base;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BulletinTest {
    private static final LocalDate DATE = LocalDate.of(2025, 11, 14);

    @Test
    void providesTheNamedConstructorForPdfReadings() {
        assertEquals(new Bulletin(DATE, "Искър", null, null, null, null, null),
                new Bulletin(DATE, "Искър", null, null, null, null));
    }

    @Test
    void requiresADate() {
        assertThrows(NullPointerException.class, () -> new Bulletin(null, null, "ISKA", null, null, null, null));
    }

    @ParameterizedTest
    @CsvSource({",", "Искър, ISKA", "' ',", ", ' '"})
    void requiresExactlyOneNonBlankDamIdentifier(String name, String code) {
        assertThrows(IllegalArgumentException.class, () -> new Bulletin(DATE, name, code, null, null, null, null));
    }
}
