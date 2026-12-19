package com.personal.bluegauge.converter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class BulletinConverterTest {
    @TempDir
    Path directory;

    @Test
    void mapsTheSplitDamNamePrintedInTheAugust2021Bulletin() {
        assertEquals("ALST", DamCodeMapper.codeFor("Александър Стамболийс ки"));
    }

    @Test
    void skipsKokalyaneWithoutFailingTheConversion() throws IOException, InterruptedException {
        Conversion result = convert("12112025_Bulletin_Daily.pdf");

        assertEquals(53, result.inserts());
        assertFalse(result.diagnostics().contains("Кокаляне"), result.diagnostics());
    }

    @Test
    void includesThePdfPathInTheFontWarning() throws IOException, InterruptedException {
        Conversion result = convert("25022022_Bulletin_Daily.pdf");

        assertEquals(53, result.inserts());
        String warning = result.pdf() + ": Format 14 cmap table is not supported and will be ignored";
        assertTrue(result.diagnostics().contains(warning), result.diagnostics());
    }

    private Conversion convert(String filename) throws IOException, InterruptedException {
        Path input = Files.createDirectory(directory.resolve("pdfs"));
        Path pdf = input.resolve(filename);
        String resource = "/bulletins/" + filename;
        try (InputStream source = getClass().getResourceAsStream(resource)) {
            assertNotNull(source, "Missing test bulletin " + resource);
            Files.copy(source, pdf);
        }

        Path sql = directory.resolve("output.sql");
        Path errors = directory.resolve("stderr.txt");
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Process process = new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
                BulletinConverter.class.getName(), input.toString())
                .redirectOutput(sql.toFile())
                .redirectError(errors.toFile())
                .start();
        if (!process.waitFor(30, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            fail("Bulletin converter timed out");
        }

        String diagnostics = Files.readString(errors);
        assertEquals(0, process.exitValue(), diagnostics);
        try (var lines = Files.lines(sql)) {
            long inserts = lines.filter(line -> line.startsWith("INSERT INTO daily_dam_data")).count();
            return new Conversion(pdf, inserts, diagnostics);
        }
    }

    private record Conversion(Path pdf, long inserts, String diagnostics) {
    }
}
