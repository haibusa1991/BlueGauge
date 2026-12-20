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
import java.util.logging.Logger;
import java.util.stream.Stream;

public final class BulletinConverter {
    private BulletinConverter() {
    }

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

        boolean success = true;
        for (Path file : files) {
            try {
                for (Bulletin reading : readBulletin(file, processor, warningLog)) {
                    if ("Кокаляне".equals(reading.damName())) {
                        continue;
                    }
                    try {
                        System.out.println(SqlExporter.toInsert(reading));
                    } catch (IllegalArgumentException e) {
                        System.err.printf("%s: %s%n", file, e.getMessage());
                        success = false;
                    }
                }
            } catch (IOException | RuntimeException e) {
                System.err.printf("%s: %s%n", file, e.getMessage());
                success = false;
            }
        }
        return success && !System.out.checkError();
    }

    private static List<Bulletin> readBulletin(Path file, BulletinProcessor processor, Logger warningLog)
            throws IOException {
        Filter previousFilter = warningLog == null ? null : warningLog.getFilter();
        if (warningLog != null) {
            warningLog.setFilter(record -> {
                if (previousFilter != null && !previousFilter.isLoggable(record)) {
                    return false;
                }
                if (record.getLevel().intValue() >= Level.WARNING.intValue()) {
                    record.setMessage(file + ": " + record.getMessage());
                }
                return true;
            });
        }
        try (InputStream document = Files.newInputStream(file)) {
            return processor.process(file.getFileName().toString(), document);
        } finally {
            if (warningLog != null) {
                warningLog.setFilter(previousFilter);
            }
        }
    }
}
