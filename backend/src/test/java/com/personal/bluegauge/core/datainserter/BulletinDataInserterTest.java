package com.personal.bluegauge.core.datainserter;

import com.personal.bluegauge.base.Bulletin;
import com.personal.bluegauge.base.BulletinProcessor;
import com.personal.bluegauge.external.MoewClient;
import com.personal.bluegauge.external.MoewUriBuilder;
import com.personal.bluegauge.persistence.entities.DailyDamData;
import com.personal.bluegauge.persistence.repositories.DailyDamDataRepository;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BulletinDataInserterTest {

    private static final LocalDate BULLETIN_DATE = LocalDate.of(2026, 12, 23);
    private static final String JOB_ID = "test-job";
    private static final byte[] DOCUMENT = {1, 0, 3};

    @Mock
    private DailyDamDataRepository repository;
    @Mock
    private MoewClient client;
    @Mock
    private BulletinProcessor processor;
    @Mock
    private BulletinToDailyDamDataConverter converter;

    private final MoewUriBuilder uriBuilder = new MoewUriBuilder();
    private BulletinDataInserter inserter;

    @BeforeEach
    void setUp() {
        inserter = new BulletinDataInserter(repository, client, uriBuilder, processor, converter);
    }

    @Test
    void fetchesProcessesAndSavesTheRequestedBulletin() throws IOException {
        Bulletin parsed = new Bulletin(BULLETIN_DATE, null, "ISKA", 502_000_000, 22_697, null, Bulletin.Trend.UP);
        DailyDamData converted = DailyDamData.builder().date(BULLETIN_DATE).level(502_000_000).build();
        when(client.getBulletin(uriBuilder.buildUrl(BULLETIN_DATE))).thenReturn(DOCUMENT);
        when(processor.process(eq("23122026_Bulletin_Daily.doc"), any(InputStream.class)))
                .thenReturn(List.of(parsed));
        when(converter.convert(parsed)).thenReturn(converted);

        inserter.upsertData(BULLETIN_DATE, JOB_ID);

        ArgumentCaptor<InputStream> input = ArgumentCaptor.forClass(InputStream.class);
        verify(processor).process(eq("23122026_Bulletin_Daily.doc"), input.capture());
        assertThat(input.getValue().readAllBytes()).containsExactly(DOCUMENT);
        verify(repository).upsertAll(List.of(converted));
    }

    @Test
    void submitsAllConvertedReadingsToTheRepository() {
        Bulletin missing = new Bulletin(BULLETIN_DATE, null, "ISKA", null, 2_000, null, Bulletin.Trend.UP);
        Bulletin zero = new Bulletin(BULLETIN_DATE, null, "TICH", 0, null, null, null);
        DailyDamData convertedMissing = DailyDamData.builder().date(BULLETIN_DATE).inflow(2_000).build();
        DailyDamData convertedZero = DailyDamData.builder().date(BULLETIN_DATE).level(0).build();
        when(client.getBulletin(uriBuilder.buildUrl(BULLETIN_DATE))).thenReturn(DOCUMENT);
        when(processor.process(eq(uriBuilder.getFilename(BULLETIN_DATE)), any(InputStream.class)))
                .thenReturn(List.of(missing, zero));
        when(converter.convert(missing)).thenReturn(convertedMissing);
        when(converter.convert(zero)).thenReturn(convertedZero);

        inserter.upsertData(BULLETIN_DATE, JOB_ID);

        verify(repository).upsertAll(List.of(convertedMissing, convertedZero));
    }

    @Test
    void makesNoWritesWhenTheBulletinIsMissing() {
        when(client.getBulletin(uriBuilder.buildUrl(BULLETIN_DATE))).thenThrow(mock(FeignException.NotFound.class));

        inserter.upsertData(BULLETIN_DATE, JOB_ID);

        verifyNoInteractions(processor, converter);
        verify(repository, never()).upsertAll(anyList());
    }

    @Test
    void makesNoWritesWhenTheBulletinCannotBeParsed() {
        when(client.getBulletin(uriBuilder.buildUrl(BULLETIN_DATE))).thenReturn(DOCUMENT);
        when(processor.process(eq(uriBuilder.getFilename(BULLETIN_DATE)), any(InputStream.class)))
                .thenThrow(new IllegalArgumentException("Invalid bulletin"));

        inserter.upsertData(BULLETIN_DATE, JOB_ID);

        verifyNoInteractions(converter);
        verify(repository, never()).upsertAll(anyList());
    }
}
