package com.personal.bluegauge.converter;

import com.personal.bluegauge.base.Bulletin;

import java.util.Objects;

/** Formats individual bulletin readings as inserts into daily_dam_data. */
public final class SqlExporter {
    private static final String INSERT = "INSERT INTO daily_dam_data (date, level, inflow, outflow, trend, dam_code) VALUES (%s, %s, %s, %s, %s, %s);";

    private SqlExporter() {
    }

    /** Uses the reading's dam code if supplied, or resolves it from the dam name. */
    public static String toInsert(Bulletin reading) {
        String damCode = reading.damCode();
        if (damCode == null) {
            damCode = DamCodeMapper.codeFor(reading.damName());
        }

        Bulletin.Trend trend = reading.trend();
        return INSERT.formatted(
                quote(reading.date().toString()),
                Objects.toString(reading.levelCubicMetres(), "NULL"),
                Objects.toString(reading.averageDailyInflowLitresPerSecond(), "NULL"),
                Objects.toString(reading.averageDailyOutflowLitresPerSecond(), "NULL"),
                trend == null ? "NULL" : quote(trend.name()),
                quote(damCode));
    }

    private static String quote(String value) {
        return "'" + value.replace("'", "''") + "'";
    }
}
