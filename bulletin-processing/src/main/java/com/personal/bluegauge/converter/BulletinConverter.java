package com.personal.bluegauge.converter;

import com.personal.bluegauge.base.Bulletin;
import com.personal.bluegauge.base.BulletinProcessor;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.logging.Filter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

public final class BulletinConverter {
    static boolean convert(Path directory, String extension, BulletinProcessor processor, Logger warningLog)
            throws IOException {
        if (!Files.isDirectory(directory)) {
            throw new IllegalArgumentException("Expected a bulletin directory: " + directory);
        }

        List<Path> files;
        try (Stream<Path> paths = Files.walk(directory)) {
            files = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(extension))
                    .sorted()
                    .toList();
        }

        boolean success = files.stream()
                .map(file -> convertFile(file, processor, warningLog))
                .reduce(true, Boolean::logicalAnd);

        return success && !System.out.checkError();
    }

    private static boolean convertFile(Path file, BulletinProcessor processor, Logger warningLog) {
        List<Bulletin> readings;
        try {
            readings = readWithWarnings(file, processor, warningLog);
        } catch (IOException | RuntimeException e) {
            System.err.printf("%s: %s%n", file, e.getMessage());
            return false;
        }

        return readings.stream()
                .filter(reading -> !"Кокаляне".equals(reading.damName()))
                .map(reading -> writeReading(file, reading))
                .reduce(true, Boolean::logicalAnd);
    }

    private static boolean writeReading(Path file, Bulletin reading) {
        try {
            System.out.println(SqlExporter.toInsert(reading));
            return true;
        } catch (IllegalArgumentException e) {
            System.err.printf("%s: %s%n", file, e.getMessage());
            return false;
        }
    }

    private static List<Bulletin> readWithWarnings(Path file, BulletinProcessor processor, Logger warningLog)
            throws IOException {
        if (warningLog == null) {
            return readBulletin(file, processor);
        }

        Filter previousFilter = warningLog.getFilter();
        warningLog.setFilter(record -> labelWarning(record, file, previousFilter));
        try {
            return readBulletin(file, processor);
        } finally {
            warningLog.setFilter(previousFilter);
        }
    }

    private static boolean labelWarning(LogRecord record, Path file, Filter previousFilter) {
        if (previousFilter != null && !previousFilter.isLoggable(record)) {
            return false;
        }

        if (record.getLevel().intValue() >= Level.WARNING.intValue()) {
            record.setMessage(file + ": " + record.getMessage());
        }

        return true;
    }

    private static List<Bulletin> readBulletin(Path file, BulletinProcessor processor) throws IOException {
        try (InputStream document = Files.newInputStream(file)) {
            return processor.process(file.getFileName().toString(), document);
        }
    }
}
