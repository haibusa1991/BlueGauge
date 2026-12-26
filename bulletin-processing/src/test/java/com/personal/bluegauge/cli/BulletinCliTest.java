package com.personal.bluegauge.cli;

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
        Conversion result = run(input.toString(), "pdf");

        assertEquals(53, result.sql().size(), result.diagnostics());
        assertTrue(result.sql().stream().allMatch(line -> line.startsWith(INSERT + "'2025-11-12', ")));
        assertTrue(result.sql().contains(INSERT + "'2025-11-12', 5421000, 2345, 2896, 'OVERFLOW', 'PANC');"));
        assertFalse(result.diagnostics().contains("Кокаляне"), result.diagnostics());
    }

    @Test
    void exportsASinglePdf() throws IOException, InterruptedException {
        Path pdf = directory.resolve("25022022_Bulletin_Daily.pdf");
        copyFixture(pdf.getFileName().toString(), pdf);
        Conversion result = run(pdf.toString(), "pdf");

        assertEquals(53, result.sql().size(), result.diagnostics());
    }

    @Test
    void exportsOnlyDocFilesInSortedPathOrderIncludingSubdirectories() throws IOException, InterruptedException {
        Path input = Files.createDirectory(directory.resolve("mixed bulletins"));
        Path nested = Files.createDirectory(input.resolve("archive"));
        copyFixture(DOC, nested.resolve("13112025_Bulletin_Daily.DOC"));
        copyFixture(DOC, input.resolve(DOC));
        copyFixture(PDF, input.resolve(PDF));
        Files.createFile(input.resolve("ignored.docx"));

        Conversion result = run(input.toString(), "doc");

        assertEquals(106, result.sql().size(), result.diagnostics());
        assertTrue(result.sql().subList(0, 53).stream().allMatch(line -> line.startsWith(INSERT + "'2025-11-14', ")));
        assertTrue(result.sql().subList(53, 106).stream().allMatch(line -> line.startsWith(INSERT + "'2025-11-13', ")));
        assertEquals(INSERT + "'2025-11-14', 523295000, 6779, 3675, 'UP', 'ISKA');", result.sql().getFirst());
        assertEquals(INSERT + "'2025-11-13', 16512000, NULL, NULL, 'DOWN', 'ROKL');", result.sql().getLast());
    }

    @Test
    void reportsADamagedDocAndStopsBeforeLaterFiles() throws IOException, InterruptedException {
        Path input = Files.createDirectory(directory.resolve("bulletins"));
        copyFixture(DOC, input.resolve("12112025_Bulletin_Daily.doc"));
        Path damaged = input.resolve("13112025_Bulletin_Daily.doc");
        try (InputStream source = fixture(DOC)) {
            Files.write(damaged, source.readNBytes(16));
        }
        copyFixture(DOC, input.resolve(DOC));

        Conversion result = run(input.toString(), "doc");

        assertTrue(result.diagnostics().contains("Unable to read DOC bulletin " + damaged.getFileName()),
                result.diagnostics());
        assertEquals(53, result.sql().size(), result.diagnostics());
        assertTrue(result.sql().stream().allMatch(line -> line.startsWith(INSERT + "'2025-11-12', ")));
    }

    @Test
    void producesNoSqlWhenNoFilesMatch() throws IOException, InterruptedException {
        Path input = Files.createDirectory(directory.resolve("bulletins"));
        copyFixture(PDF, input.resolve(PDF));

        Conversion result = run(input.toString(), "DOC");

        assertTrue(result.sql().isEmpty());
    }

    @Test
    void rejectsMissingInputPath() throws IOException, InterruptedException {
        Conversion result = run();

        assertTrue(result.diagnostics().contains("Usage: java -jar"), result.diagnostics());
        assertTrue(result.sql().isEmpty());
    }

    @Test
    void requiresFileTypeEvenWhenTheDirectoryContainsPdfs() throws IOException, InterruptedException {
        copyFixture(PDF, directory.resolve(PDF));

        Conversion result = run(directory.toString());

        assertTrue(result.diagnostics().contains("<bulletin-file-or-directory> <pdf|doc>"), result.diagnostics());
        assertTrue(result.sql().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"docx", "", "fileType=doc"})
    void rejectsInvalidFileTypeArguments(String fileType) throws IOException, InterruptedException {
        Conversion result = run(directory.toString(), fileType);

        assertTrue(result.diagnostics().contains("<bulletin-file-or-directory> <pdf|doc>"), result.diagnostics());
        assertTrue(result.sql().isEmpty());
    }

    @Test
    void exportsASingleDoc() throws IOException, InterruptedException {
        Path doc = directory.resolve(DOC);
        copyFixture(DOC, doc);

        Conversion result = run(doc.toString(), "doc");

        assertEquals(53, result.sql().size(), result.diagnostics());
        assertEquals(INSERT + "'2025-11-14', 523295000, 6779, 3675, 'UP', 'ISKA');", result.sql().getFirst());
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

        return new Conversion(Files.readAllLines(sql), Files.readString(errors));
    }

    private record Conversion(List<String> sql, String diagnostics) {
    }
}
