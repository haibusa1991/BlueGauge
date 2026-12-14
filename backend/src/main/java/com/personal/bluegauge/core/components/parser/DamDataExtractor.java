package com.personal.bluegauge.core.components.parser;

import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DamDataExtractor {
    private final DamDataParser damDataParser;

    public List<DamData> extract(PDDocument dailyBulletin) throws IOException {
        PDFTextStripper stripper = new PDFTextStripper();
        stripper.setStartPage(4);
        stripper.setEndPage(7);

        String text = stripper.getText(dailyBulletin);

        return Arrays.stream(text.split("\\R"))
                .filter(row -> !row.isBlank())
                .filter(row -> row.matches("^\\s*(?:\\d+\\s+)?(?:БДДР|БДИБР|БДЗБР|БДЧР).*\\d.*"))
                .map(row -> row.split("\\s"))
                .map(damDataParser::parseDam)
                .toList();
    }
}
