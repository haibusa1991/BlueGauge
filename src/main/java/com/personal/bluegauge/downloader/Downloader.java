package com.personal.bluegauge.downloader;

import feign.FeignException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
@Component
@RequiredArgsConstructor
public class Downloader {
    private final MoewClient moewClient;

    @PostConstruct
    void init() {
//        downloadFile();
    }

    @SneakyThrows
    public void downloadFile() {
        String baseDirectory = "/home/plamen/repos/scraper";
        Path path = Path.of(baseDirectory);
        Files.createDirectories(path);

        for (int year = 2020; year <= 2025; year++) {
            String currentYear = baseDirectory + "/" + year;
            Files.createDirectories(Path.of(currentYear));

            for (int month = 1; month <= 12; month++) {
                String monthString = String.format("%02d", month);
                String monthDirectory = currentYear + "/" + monthString;
                Files.createDirectories(Path.of(monthDirectory));

                for (int day = 1; day <= 31; day++) {
                    String dayString = String.format("%02d", day);

                    try {
                        byte[] bytes = moewClient.downloadFile(dayString, monthString, String.valueOf(year));

                        String filename = String.format("%s/%s%s%d_Bulletin_Daily.pdf", monthDirectory, dayString, monthString, year);
                        log.info("Downloading file: {}", filename);

                        Path filePath = Path.of(filename);
                        if(bytes!=null && bytes.length>0) {
                            Files.write(filePath, bytes);
                        }
                    } catch (FeignException f) {
                        log.error(f.getMessage().split("\n")[0]);
                    }
                }

            }
        }
    }
}
