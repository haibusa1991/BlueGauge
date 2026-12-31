package com.personal.bluegauge.core.datainserter;

import com.personal.bluegauge.base.Bulletin;
import com.personal.bluegauge.base.BulletinProcessor;
import com.personal.bluegauge.external.MoewClient;
import com.personal.bluegauge.external.MoewUriBuilder;
import com.personal.bluegauge.persistence.entities.DailyDamData;
import com.personal.bluegauge.persistence.repositories.DailyDamDataRepository;
import feign.FeignException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.annotation.Scheduled;

import java.io.InputStream;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReconciliationDataInserterTest {

    @Mock
    private DailyDamDataRepository repository;
    @Mock
    private MoewClient client;
    @Mock
    private BulletinProcessor processor;
    @Mock
    private BulletinToDailyDamDataConverter converter;

    private final MoewUriBuilder uriBuilder = new MoewUriBuilder();

    @Test
    void schedulesReconciliationInTheConfiguredTimezone() throws NoSuchMethodException {
        Scheduled schedule = ReconciliationDataInserter.class.getDeclaredMethod("reconcile").getAnnotation(Scheduled.class);

        assertThat(schedule).isNotNull();
        assertThat(schedule.zone()).isEqualTo("${bluegauge.timezone}");
    }

    @Test
    void reconcilesSevenDaysFromTheSofiaDateDespiteInvalidAndMissingBulletins() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-22T22:30:00Z"), ZoneId.of("Europe/Sofia"));
        LocalDate today = LocalDate.of(2026, 12, 23);
        LocalDate correctedDate = today.minusDays(2);
        byte[] document = {1, 0, 3};
        Bulletin corrected = new Bulletin(correctedDate, null, "ISKA", 503_000_000, null, null, Bulletin.Trend.UP);
        DailyDamData converted = DailyDamData.builder().date(correctedDate).level(503_000_000).build();
        doThrow(mock(FeignException.NotFound.class)).when(client).getBulletin(any(URI.class));
        doReturn(document).when(client).getBulletin(uriBuilder.buildUrl(today));
        doReturn(document).when(client).getBulletin(uriBuilder.buildUrl(correctedDate));
        when(processor.process(eq(uriBuilder.getFilename(today)), any(InputStream.class)))
                .thenThrow(new IllegalArgumentException("Invalid bulletin"));
        when(processor.process(eq(uriBuilder.getFilename(correctedDate)), any(InputStream.class)))
                .thenReturn(List.of(corrected));
        when(converter.convert(corrected)).thenReturn(converted);
        var bulletinInserter = new BulletinDataInserter(repository, client, uriBuilder, processor, converter);
        var reconciliationInserter = new ReconciliationDataInserter(bulletinInserter, clock);

        reconciliationInserter.reconcile();

        ArgumentCaptor<URI> requestedUrls = ArgumentCaptor.forClass(URI.class);
        verify(client, times(7)).getBulletin(requestedUrls.capture());
        List<URI> urls = requestedUrls.getAllValues();
        for (int daysAgo = 0; daysAgo < urls.size(); daysAgo++) {
            assertThat(urls.get(daysAgo)).isEqualTo(uriBuilder.buildUrl(today.minusDays(daysAgo)));
        }
        verify(repository).upsertAll(List.of(converted));
        verifyNoMoreInteractions(repository);
    }
}
