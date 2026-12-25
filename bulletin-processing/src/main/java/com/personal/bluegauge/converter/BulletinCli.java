package com.personal.bluegauge.converter;

import com.personal.bluegauge.doc.DocBulletinProcessor;
import com.personal.bluegauge.pdf.PdfBulletinProcessor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.logging.Logger;

public final class BulletinCli {
    private static final String FILE_TYPE_OPTION = "-DfileType=";

    public static void main(String[] args) {
        try {
            int status = run(args);
            if (status != 0) {
                System.exit(status);
            }
        } catch (IOException | UncheckedIOException | IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }

    private static int run(String[] args) throws IOException {
        if (args.length == 0 || args.length > 2) {
            return usage();
        }

        if (args.length == 2 && !args[1].startsWith(FILE_TYPE_OPTION)) {
            return usage();
        }

        String fileType = args.length == 1 ? "pdf"
                : args[1].substring(FILE_TYPE_OPTION.length()).toLowerCase(Locale.ROOT);
        return switch (fileType) {
            case "pdf" -> convertPdf(Path.of(args[0])) ? 0 : 1;
            case "doc" -> convertDoc(Path.of(args[0])) ? 0 : 1;
            default -> usage();
        };
    }

    private static int usage() {
        System.err.println("Usage: java -jar bluegauge-bulletin-processing-0.0.1-SNAPSHOT.jar "
                + "<bulletin-directory> [-DfileType=pdf|doc]");
        return 2;
    }

    private static boolean convertPdf(Path directory) throws IOException {
        // Keep PDFBox on java.util.logging so FontBox warnings can be labeled with the PDF path.
        System.getProperties().putIfAbsent("org.apache.commons.logging.LogFactory",
                "org.apache.commons.logging.impl.LogFactoryImpl");
        Logger warningLog = Logger.getLogger("org.apache.fontbox.ttf.CmapSubtable");
        return BulletinConverter.convert(directory, ".pdf", new PdfBulletinProcessor(), warningLog);
    }

    private static boolean convertDoc(Path directory) throws IOException {
        System.getProperties().putIfAbsent("log4j.provider",
                "org.apache.logging.log4j.simple.internal.SimpleProvider");
        return BulletinConverter.convert(directory, ".doc", new DocBulletinProcessor(), null);
    }
}
