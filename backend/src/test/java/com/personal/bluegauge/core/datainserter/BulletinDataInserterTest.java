package com.personal.bluegauge.core.datainserter;

import com.personal.bluegauge.base.Bulletin;
import com.personal.bluegauge.base.BulletinProcessor;
import com.personal.bluegauge.external.MoewClient;
import com.personal.bluegauge.external.MoewUriBuilder;
import com.personal.bluegauge.persistence.entities.DailyDamData;
import com.personal.bluegauge.persistence.repositories.DailyDamDataRepository;
import feign.FeignException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BulletinDataInserterTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 23);
    private static final LocalDate YESTERDAY = TODAY.minusDays(1);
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
    private MockedStatic<LocalDate> localDate;

    @BeforeEach
    void setUp() {
        localDate = mockStatic(LocalDate.class, CALLS_REAL_METHODS);
        localDate.when(LocalDate::now).thenReturn(TODAY);
        inserter = new BulletinDataInserter(repository, client, uriBuilder, processor, converter);
    }

    @AfterEach
    void restoreDate() {
        localDate.close();
    }

    @Test
    void skipsFetchWhenTodayIsAlreadyStored() {
        when(repository.findLastUpdated()).thenReturn(Optional.of(TODAY));

        inserter.addTodayData();

        verifyNoInteractions(client, processor, converter);
        verify(repository, never()).upsertAll(anyList());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void fetchesAndSavesTodayWhenThereIsNoReadingForToday(boolean hasOlderReading) throws IOException {
        when(repository.findLastUpdated()).thenReturn(hasOlderReading ? Optional.of(YESTERDAY) : Optional.empty());
        Bulletin parsed = new Bulletin(TODAY, null, "ISKA", 502_000_000, 22_697, null, Bulletin.Trend.UP);
        DailyDamData converted = DailyDamData.builder().date(TODAY).level(502_000_000).build();
        when(client.getBulletin(uriBuilder.buildUrl(TODAY))).thenReturn(DOCUMENT);
        when(processor.process(eq("23122026_Bulletin_Daily.doc"), any(InputStream.class)))
                .thenReturn(List.of(parsed));
        when(converter.convert(parsed)).thenReturn(converted);

        inserter.addTodayData();

        ArgumentCaptor<InputStream> input = ArgumentCaptor.forClass(InputStream.class);
        verify(processor).process(eq("23122026_Bulletin_Daily.doc"), input.capture());
        assertThat(input.getValue().readAllBytes()).containsExactly(DOCUMENT);
        verify(repository).upsertAll(List.of(converted));
    }

    @Test
    void submitsAllConvertedReadingsToTheRepository() {
        Bulletin missing = new Bulletin(TODAY, null, "ISKA", null, 2_000, null, Bulletin.Trend.UP);
        Bulletin zero = new Bulletin(TODAY, null, "TICH", 0, null, null, null);
        DailyDamData convertedMissing = DailyDamData.builder().date(TODAY).inflow(2_000).build();
        DailyDamData convertedZero = DailyDamData.builder().date(TODAY).level(0).build();
        when(client.getBulletin(uriBuilder.buildUrl(TODAY))).thenReturn(DOCUMENT);
        when(processor.process(eq(uriBuilder.getFilename(TODAY)), any(InputStream.class)))
                .thenReturn(List.of(missing, zero));
        when(converter.convert(missing)).thenReturn(convertedMissing);
        when(converter.convert(zero)).thenReturn(convertedZero);

        inserter.addTodayData();

        verify(repository).upsertAll(List.of(convertedMissing, convertedZero));
    }

    @Test
    void makesNoWritesWhenTodaysBulletinIsMissing() {
        when(client.getBulletin(uriBuilder.buildUrl(TODAY))).thenThrow(mock(FeignException.NotFound.class));

        inserter.addTodayData();

        verifyNoInteractions(processor, converter);
        verify(repository, never()).upsertAll(anyList());
    }

    @Test
    void makesNoWritesWhenTodaysBulletinCannotBeParsed() {
        when(client.getBulletin(uriBuilder.buildUrl(TODAY))).thenReturn(DOCUMENT);
        when(processor.process(eq(uriBuilder.getFilename(TODAY)), any(InputStream.class)))
                .thenThrow(new IllegalArgumentException("Invalid bulletin"));

        inserter.addTodayData();

        verifyNoInteractions(converter);
        verify(repository, never()).upsertAll(anyList());
    }

    @Test
    void reconcilesACorrectedReadingAfterAnotherDateFails() {
        Bulletin corrected = new Bulletin(YESTERDAY, null, "ISKA", 503_000_000, null, null, Bulletin.Trend.UP);
        DailyDamData converted = DailyDamData.builder().date(YESTERDAY).level(503_000_000).build();
        doThrow(mock(FeignException.NotFound.class)).when(client).getBulletin(any(URI.class));
        doReturn(DOCUMENT).when(client).getBulletin(uriBuilder.buildUrl(TODAY));
        doReturn(DOCUMENT).when(client).getBulletin(uriBuilder.buildUrl(YESTERDAY));
        when(processor.process(eq(uriBuilder.getFilename(TODAY)), any(InputStream.class)))
                .thenThrow(new IllegalArgumentException("Invalid bulletin"));
        when(processor.process(eq(uriBuilder.getFilename(YESTERDAY)), any(InputStream.class)))
                .thenReturn(List.of(corrected));
        when(converter.convert(corrected)).thenReturn(converted);

        inserter.reconcileLastWeek();

        var processingOrder = inOrder(processor, repository);
        processingOrder.verify(processor).process(eq(uriBuilder.getFilename(TODAY)), any(InputStream.class));
        processingOrder.verify(repository).upsertAll(List.of(converted));
    }
}
