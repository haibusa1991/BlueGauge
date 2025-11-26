package com.personal.bluegauge.core.components;

import com.personal.bluegauge.core.components.parser.DamData;
import com.personal.bluegauge.core.components.parser.DamDataExtractor;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ParserAutoStart implements ApplicationRunner {
    private final DamDataExtractor damDataExtractor;

    @Override
    public void run(ApplicationArguments args) throws Exception {
//        DefaultResourceLoader loader = new DefaultResourceLoader();
//        File file = loader.getResource("classpath:bulletin.pdf").getFile();
//
//        PDDocument pdDocument = Loader.loadPDF(file);
//        List<DamData> dams = damDataExtractor.extract(pdDocument);
//        System.out.println();
    }
}
