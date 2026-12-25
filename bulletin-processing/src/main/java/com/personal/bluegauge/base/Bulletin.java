package com.personal.bluegauge.base;

import java.time.LocalDate;
import java.util.Objects;

/**
 * One dam entry from a bulletin. A reported zero is represented as a numeric zero.
 *
 * @param date calendar date derived from the bulletin filename, required
 * @param damName dam name as reported in the bulletin, non-blank if supplied
 * @param damCode mapped dam code, non-blank if supplied. Exactly one of damName and damCode is required.
 * @param levelCubicMetres present volume in cubic metres (m³), obtained by multiplying the
 *                         bulletin value in million m³ by 1,000,000, or null if unreported
 * @param averageDailyInflowLitresPerSecond average daily inflow in litres per second (L/s),
 *                                          obtained by multiplying the bulletin value in m³/s by 1,000,
 *                                          or null if unreported
 * @param averageDailyOutflowLitresPerSecond average daily outflow in litres per second (L/s),
 *                                           obtained by multiplying the bulletin value in m³/s by 1,000,
 *                                           or null if unreported
 * @param trend reported change in level or overflow, or null if unreported
 */
public record Bulletin(
        LocalDate date,
        String damName,
        String damCode,
        Integer levelCubicMetres,
        Integer averageDailyInflowLitresPerSecond,
        Integer averageDailyOutflowLitresPerSecond,
        Trend trend
) {
    public Bulletin(LocalDate date, String damName, Integer levelCubicMetres,
                    Integer averageDailyInflowLitresPerSecond, Integer averageDailyOutflowLitresPerSecond,
                    Trend trend) {
        this(date, Objects.requireNonNull(damName), null, levelCubicMetres,
                averageDailyInflowLitresPerSecond, averageDailyOutflowLitresPerSecond, trend);
    }

    public Bulletin {
        Objects.requireNonNull(date);

        if ((damName == null) == (damCode == null)) {
            throw new IllegalArgumentException("Supply exactly one dam name or dam code");
        }
        if (damName != null && damName.isBlank()) {
            throw new IllegalArgumentException("The dam name must contain text");
        }
        if (damCode != null && damCode.isBlank()) {
            throw new IllegalArgumentException("The dam code must contain text");
        }
    }

    public enum Trend {
        UP,
        DOWN,
        SIDE,
        OVERFLOW
    }
}
