package com.personal.bluegauge.doc;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

final class DocBulletinBootstrap {
    static void main() throws IOException {
        System.getProperties().putIfAbsent("log4j.provider",
                "org.apache.logging.log4j.simple.internal.SimpleProvider");
        Path path = Path.of("doc-converter", "14112025_Bulletin_Daily.doc");
        try (InputStream document = Files.newInputStream(path)) {
            new DocBulletinProcessor().process(path.getFileName().toString(), document)
                    .forEach(System.out::println);
        }
    }
}
