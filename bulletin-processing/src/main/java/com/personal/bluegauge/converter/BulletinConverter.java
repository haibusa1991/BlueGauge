package com.personal.bluegauge.converter;

import com.personal.bluegauge.base.Bulletin;
import com.personal.bluegauge.base.BulletinProcessor;
import com.personal.bluegauge.pdf.PdfBulletinProcessor;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.logging.Filter;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

public final class BulletinConverter {
    private static final String INSERT = "INSERT INTO daily_dam_data (date, level, inflow, outflow, trend, dam_code) VALUES (%s, %s, %s, %s, %s, %s);\n";
    private static final Logger CMAP_LOG = Logger.getLogger("org.apache.fontbox.ttf.CmapSubtable");

    static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Usage: java -jar bluegauge-bulletin-processing-0.0.1-SNAPSHOT.jar <bulletin-directory>");
            System.exit(2);
            return;
        }

        // Keep PDFBox on java.util.logging so the CLI can label FontBox warnings with the PDF path.
        System.getProperties().putIfAbsent("org.apache.commons.logging.LogFactory",
                "org.apache.commons.logging.impl.LogFactoryImpl");
        try {
            if (!convert(Path.of(args[0]))) {
                System.exit(1);
            }
        } catch (IOException | UncheckedIOException | IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }

    private static boolean convert(Path directory) throws IOException {
        if (!Files.isDirectory(directory)) {
            throw new IllegalArgumentException("Expected a bulletin directory: " + directory);
        }

        List<Path> pdfs;
        try (Stream<Path> paths = Files.walk(directory)) {
            pdfs = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".pdf"))
                    .sorted()
                    .toList();
        }

        BulletinProcessor processor = new PdfBulletinProcessor();
        boolean success = true;
        for (Path pdf : pdfs) {
            try {
                for (Bulletin reading : readPdf(processor, pdf)) {
                    String damName = reading.damName();
                    if ("Кокаляне".equals(damName)) {
                        continue;
                    }
                    String damCode;
                    try {
                        damCode = DamCodeMapper.codeFor(damName);
                    } catch (IllegalArgumentException e) {
                        System.err.printf("%s: %s%n", pdf, e.getMessage());
                        success = false;
                        continue;
                    }
                    printInsert(reading, damCode);
                }
            } catch (IOException | IllegalArgumentException e) {
                System.err.printf("%s: %s%n", pdf, e.getMessage());
                success = false;
            }
        }
        return success && !System.out.checkError();
    }

    private static List<Bulletin> readPdf(BulletinProcessor processor, Path pdf) throws IOException {
        Filter previousFilter = CMAP_LOG.getFilter();
        CMAP_LOG.setFilter(record -> {
            if (previousFilter != null && !previousFilter.isLoggable(record)) {
                return false;
            }
            if (record.getLevel().intValue() >= Level.WARNING.intValue()) {
                record.setMessage(pdf + ": " + record.getMessage());
            }
            return true;
        });
        try (InputStream document = Files.newInputStream(pdf)) {
            return processor.process(pdf.getFileName().toString(), document);
        } finally {
            CMAP_LOG.setFilter(previousFilter);
        }
    }

    private static void printInsert(Bulletin reading, String damCode) {
        Bulletin.Trend trend = reading.trend();
        System.out.printf(INSERT,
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
