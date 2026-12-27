package com.personal.bluegauge.external;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class MoewUriBuilderTest {

    private final MoewUriBuilder builder = new MoewUriBuilder();

    @ParameterizedTest
    @CsvSource({
            "2026-01-03, 03012026_Bulletin_Daily.doc",
            "2024-02-29, 29022024_Bulletin_Daily.doc"
    })
    void buildsEncodedUriAndFilename(LocalDate date, String filename) {
        assertThat(builder.getFilename(date)).isEqualTo(filename);
        assertThat(builder.buildUrl(date).toASCIIString()).isEqualTo(
                "https://www.moew.government.bg/static/media/ups/tiny/Water%20Daily%20Bulletin/" + filename);
    }
}
