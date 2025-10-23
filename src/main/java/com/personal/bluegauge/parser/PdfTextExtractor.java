package com.personal.bluegauge.parser;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@Component
@RequiredArgsConstructor
public class PdfTextExtractor {

    private final ResourceLoader resourceLoader;
    private final DailyDamDataParser damParser;

    @PostConstruct
    void init() throws IOException {
        extract();
    }

    public void extract() throws IOException {

        Resource resource = resourceLoader.getResource("classpath:bulletin.pdf");
        PDDocument pdDocument = Loader.loadPDF(resource.getFile());

        PDFTextStripper stripper = new PDFTextStripper();
        stripper.setStartPage(4);
        stripper.setEndPage(7);

        String text = stripper.getText(pdDocument);
        List<DailyDamData> list = Arrays.stream(text.split("\\R"))
                .filter(row -> !row.isBlank())
                .filter(row -> row.matches("^\\s*(?:\\d+\\s+)?(?:БДДР|БДИБР|БДЗБР|БДЧР).*\\d.*"))
                .map(row -> row.split("\\s"))
                .map(damParser::parseDam)
                .toList();
    }
}
