package com.personal.bluegauge.core.datainserter;

import com.personal.bluegauge.persistence.repositories.DailyDamDataRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DailyDataInserterTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-22T22:30:00Z"), ZoneId.of("Europe/Sofia"));
    private static final LocalDate SOFIA_TODAY = LocalDate.of(2026, 12, 23);

    @Mock
    private DailyDamDataRepository repository;
    @Mock
    private BulletinDataInserter bulletinDataInserter;

    private DailyDataInserter inserter;

    @BeforeEach
    void setUp() {
        inserter = new DailyDataInserter(repository, bulletinDataInserter, CLOCK);
    }

    @Test
    void schedulesDailyIngestionInTheConfiguredTimezone() throws NoSuchMethodException {
        Scheduled schedule = DailyDataInserter.class.getDeclaredMethod("insertDailyData").getAnnotation(Scheduled.class);

        assertThat(schedule).isNotNull();
        assertThat(schedule.zone()).isEqualTo("${bluegauge.timezone}");
    }

    @Test
    void skipsIngestionWhenTodaysSofiaReadingIsAlreadyStored() {
        when(repository.findLastUpdated()).thenReturn(Optional.of(SOFIA_TODAY));

        inserter.insertDailyData();

        verifyNoInteractions(bulletinDataInserter);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void requestsTodaysSofiaBulletinWhenThereIsNoReadingForToday(boolean hasOlderReading) {
        when(repository.findLastUpdated())
                .thenReturn(hasOlderReading ? Optional.of(SOFIA_TODAY.minusDays(1)) : Optional.empty());

        inserter.insertDailyData();

        verify(bulletinDataInserter).upsertData(eq(SOFIA_TODAY), anyString());
    }
}
