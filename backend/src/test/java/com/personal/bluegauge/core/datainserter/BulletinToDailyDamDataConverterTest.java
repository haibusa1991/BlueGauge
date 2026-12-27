package com.personal.bluegauge.core.datainserter;

import com.personal.bluegauge.base.Bulletin;
import com.personal.bluegauge.persistence.entities.DailyDamData;
import com.personal.bluegauge.persistence.entities.Dam;
import com.personal.bluegauge.persistence.enumeration.DamCode;
import com.personal.bluegauge.persistence.enumeration.Trend;
import com.personal.bluegauge.persistence.repositories.DamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BulletinToDailyDamDataConverterTest {

    private static final LocalDate DATE = LocalDate.of(2026, 12, 23);

    private final Dam dam = mock(Dam.class);
    private BulletinToDailyDamDataConverter converter;

    @BeforeEach
    void loadStoredDams() {
        DamRepository damRepository = mock(DamRepository.class);
        when(dam.getCode()).thenReturn(DamCode.ISKA);
        when(damRepository.findAll()).thenReturn(List.of(dam));

        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean(DamRepository.class, () -> damRepository);
            context.register(BulletinToDailyDamDataConverter.class);
            context.refresh();
            converter = context.getBean(BulletinToDailyDamDataConverter.class);
        }
    }

    @ParameterizedTest
    @EnumSource(Bulletin.Trend.class)
    void mapsMeasurementsAndTrendToTheStoredDam(Bulletin.Trend trend) {
        Bulletin bulletin = new Bulletin(DATE, null, "ISKA", 502_563_000, 22_697, 3_373, trend);

        DailyDamData result = converter.convert(bulletin);

        assertThat(result.getDam()).isSameAs(dam);
        assertThat(result.getDate()).isEqualTo(DATE);
        assertThat(result.getLevel()).isEqualTo(502_563_000);
        assertThat(result.getInflow()).isEqualTo(22_697);
        assertThat(result.getOutflow()).isEqualTo(3_373);
        assertThat(result.getTrend()).isEqualTo(Trend.valueOf(trend.name()));
    }

    @Test
    void preservesZeroAndNullFlowAndDefaultsMissingTrend() {
        Bulletin bulletin = new Bulletin(DATE, null, "ISKA", 0, 0, null, null);

        DailyDamData result = converter.convert(bulletin);

        assertThat(result.getLevel()).isZero();
        assertThat(result.getInflow()).isZero();
        assertThat(result.getOutflow()).isNull();
        assertThat(result.getTrend()).isEqualTo(Trend.SIDE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"UNKNOWN", "TICH"})
    void rejectsUnknownOrUnseededDamCodes(String code) {
        Bulletin bulletin = new Bulletin(DATE, null, code, 1, null, null, null);

        assertThatIllegalArgumentException().isThrownBy(() -> converter.convert(bulletin))
                .withMessageContaining(code);
    }
}
