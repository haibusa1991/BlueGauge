package com.personal.bluegauge.cli;

import com.personal.bluegauge.DocBulletinProcessor;
import com.personal.bluegauge.PdfBulletinProcessor;
import com.personal.bluegauge.base.BulletinProcessor;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

public class BulletinCli {
    private static final String FILE_TYPE_OPTION = "fileType=";
    private static final String USAGE_HINT = "Usage: java -jar <artefact-name>.jar <bulletin-directory> fileType=pdf|doc";

    static void main(String[] args) throws IOException {
        if (args.length < 2) {
            System.err.println(USAGE_HINT);
            System.exit(1);
            return;
        }

        Path sourcePath = Path.of(args[0]);
        String fileType = args[1].substring(FILE_TYPE_OPTION.length()).toLowerCase();

        BulletinProcessor processor = switch (fileType) {
            case "pdf" -> new PdfBulletinProcessor();
            case "doc" -> new DocBulletinProcessor();
            default -> throw new IllegalArgumentException(USAGE_HINT);
        };

        List<Path> files;
        try (Stream<Path> paths = Files.walk(sourcePath)) {
            files = paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path
                            .getFileName()
                            .toString()
                            .toLowerCase()
                            .endsWith("." + fileType))
                    .sorted()
                    .toList();
        }

        for (Path file : files) {
            try (InputStream document = Files.newInputStream(file)) {
                processor.process(file.getFileName().toString(), document)
                        .stream()
                        .filter(reading -> !"Кокаляне".equals(reading.damName()))
                        .map(SqlExporter::toInsert)
                        .forEachOrdered(System.out::println);
            }
        }
    }
}
