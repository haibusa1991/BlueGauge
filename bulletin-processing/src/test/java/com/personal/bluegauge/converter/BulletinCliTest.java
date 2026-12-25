package com.personal.bluegauge.converter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class BulletinCliTest {
    private static final String DOC = "14112025_Bulletin_Daily.doc";
    private static final String PDF = "12112025_Bulletin_Daily.pdf";
    private static final String INSERT = "INSERT INTO daily_dam_data (date, level, inflow, outflow, trend, dam_code) VALUES (";

    @TempDir
    Path directory;

    @Test
    void skipsKokalyaneWithoutFailingTheConversion() throws IOException, InterruptedException {
        Path input = Files.createDirectory(directory.resolve("mixed bulletins"));
        copyFixture(PDF, input.resolve(PDF));
        copyFixture(DOC, input.resolve(DOC));
        Conversion result = run(input.toString());

        assertEquals(0, result.exitCode(), result.diagnostics());
        assertEquals(53, result.sql().size());
        assertTrue(result.sql().stream().allMatch(line -> line.startsWith(INSERT + "'2025-11-12', ")));
        assertTrue(result.sql().contains(INSERT + "'2025-11-12', 5421000, 2345, 2896, 'OVERFLOW', 'PANC');"));
        assertFalse(result.diagnostics().contains("Кокаляне"), result.diagnostics());
    }

    @Test
    void includesThePdfPathInTheFontWarning() throws IOException, InterruptedException {
        Path pdf = directory.resolve("25022022_Bulletin_Daily.pdf");
        copyFixture(pdf.getFileName().toString(), pdf);
        Conversion result = run(directory.toString(), "-DfileType=pdf");

        assertEquals(0, result.exitCode(), result.diagnostics());
        assertEquals(53, result.sql().size());
        String warning = pdf + ": Format 14 cmap table is not supported and will be ignored";
        assertTrue(result.diagnostics().contains(warning), result.diagnostics());
    }

    @Test
    void exportsOnlyDocFilesInSortedPathOrderIncludingSubdirectories() throws IOException, InterruptedException {
        Path input = Files.createDirectory(directory.resolve("mixed bulletins"));
        Path nested = Files.createDirectory(input.resolve("archive"));
        copyFixture(DOC, nested.resolve("13112025_Bulletin_Daily.DOC"));
        copyFixture(DOC, input.resolve(DOC));
        copyFixture(PDF, input.resolve(PDF));
        Files.createFile(input.resolve("ignored.docx"));

        Conversion result = run(input.toString(), "-DfileType=doc");

        assertEquals(0, result.exitCode(), result.diagnostics());
        assertEquals(106, result.sql().size());
        assertTrue(result.sql().subList(0, 53).stream().allMatch(line -> line.startsWith(INSERT + "'2025-11-14', ")));
        assertTrue(result.sql().subList(53, 106).stream().allMatch(line -> line.startsWith(INSERT + "'2025-11-13', ")));
        assertEquals(INSERT + "'2025-11-14', 523295000, 6779, 3675, 'UP', 'ISKA');", result.sql().getFirst());
        assertEquals(INSERT + "'2025-11-13', 16512000, NULL, NULL, 'DOWN', 'ROKL');", result.sql().getLast());
        assertFalse(result.diagnostics().contains("could not find a logging provider"), result.diagnostics());
    }

    @Test
    void continuesAfterADamagedDocAndReportsItsPath() throws IOException, InterruptedException {
        Path input = Files.createDirectory(directory.resolve("bulletins"));
        Path damaged = input.resolve("13112025_Bulletin_Daily.doc");
        try (InputStream source = fixture(DOC)) {
            Files.write(damaged, source.readNBytes(16));
        }
        copyFixture(DOC, input.resolve(DOC));

        Conversion result = run(input.toString(), "-DfileType=doc");

        assertEquals(1, result.exitCode(), result.diagnostics());
        assertEquals(53, result.sql().size());
        assertTrue(result.diagnostics().contains(damaged.toString()), result.diagnostics());
    }

    @Test
    void producesNoSqlWhenNoFilesMatch() throws IOException, InterruptedException {
        Path input = Files.createDirectory(directory.resolve("bulletins"));
        copyFixture(PDF, input.resolve(PDF));

        Conversion result = run(input.toString(), "-DfileType=DOC");

        assertEquals(0, result.exitCode(), result.diagnostics());
        assertTrue(result.sql().isEmpty());
    }

    @Test
    void rejectsMissingDirectoryArgument() throws IOException, InterruptedException {
        Conversion result = run();

        assertEquals(2, result.exitCode(), result.diagnostics());
        assertTrue(result.diagnostics().contains("Usage: java -jar"), result.diagnostics());
        assertTrue(result.sql().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-DfileType=docx", "-DfileType=", "--fileType=doc"})
    void rejectsInvalidFileTypeOptions(String option) throws IOException, InterruptedException {
        Conversion result = run(directory.toString(), option);

        assertEquals(2, result.exitCode(), result.diagnostics());
        assertTrue(result.diagnostics().contains("-DfileType=pdf|doc"), result.diagnostics());
        assertTrue(result.sql().isEmpty());
    }

    @Test
    void rejectsAnInputFileAsTheDirectory() throws IOException, InterruptedException {
        Path doc = directory.resolve(DOC);
        copyFixture(DOC, doc);

        Conversion result = run(doc.toString(), "-DfileType=doc");

        assertEquals(1, result.exitCode(), result.diagnostics());
        assertTrue(result.diagnostics().contains("Expected a bulletin directory: " + doc), result.diagnostics());
        assertTrue(result.sql().isEmpty());
    }

    private static void copyFixture(String filename, Path destination) throws IOException {
        try (InputStream source = fixture(filename)) {
            Files.copy(source, destination);
        }
    }

    private static InputStream fixture(String filename) {
        String resource = "/bulletins/" + filename;
        InputStream source = BulletinCliTest.class.getResourceAsStream(resource);
        assertNotNull(source, "Missing test bulletin " + resource);
        return source;
    }

    private Conversion run(String... args) throws IOException, InterruptedException {
        Path sql = directory.resolve("output.sql");
        Path errors = directory.resolve("stderr.txt");
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        List<String> command = new ArrayList<>(List.of(java, "-cp", System.getProperty("java.class.path"),
                BulletinCli.class.getName()));
        command.addAll(List.of(args));
        Process process = new ProcessBuilder(command)
                .redirectOutput(sql.toFile())
                .redirectError(errors.toFile())
                .start();
        if (!process.waitFor(30, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            fail("Bulletin converter timed out");
        }

        return new Conversion(process.exitValue(), Files.readAllLines(sql), Files.readString(errors));
    }

    private record Conversion(int exitCode, List<String> sql, String diagnostics) {
    }
}
