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
import org.springframework.scheduling.annotation.Scheduled;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.time.LocalDate;
import java.time.ZoneId;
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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BulletinDataInserterTest {

    private static final ZoneId SOFIA_ZONE = ZoneId.of("Europe/Sofia");
    private static final LocalDate SOFIA_TODAY = LocalDate.of(2026, 12, 23);
    private static final LocalDate DEFAULT_ZONE_TODAY = SOFIA_TODAY.minusDays(1);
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
        localDate.when(() -> LocalDate.now(SOFIA_ZONE)).thenReturn(SOFIA_TODAY);
        localDate.when(LocalDate::now).thenReturn(DEFAULT_ZONE_TODAY);
        inserter = new BulletinDataInserter(repository, client, uriBuilder, processor, converter);
    }

    @AfterEach
    void restoreDate() {
        localDate.close();
    }

    @ParameterizedTest
    @ValueSource(strings = {"addTodayData", "reconcileLastWeek"})
    void schedulesJobsInSofiaTime(String methodName) throws NoSuchMethodException {
        Scheduled schedule = BulletinDataInserter.class.getDeclaredMethod(methodName).getAnnotation(Scheduled.class);

        assertThat(schedule).isNotNull();
        assertThat(schedule.zone()).isEqualTo(SOFIA_ZONE.getId());
    }

    @Test
    void skipsFetchWhenTodaysSofiaReadingIsAlreadyStored() {
        when(repository.findLastUpdated()).thenReturn(Optional.of(SOFIA_TODAY));

        inserter.addTodayData();

        verifyNoInteractions(client, processor, converter);
        verify(repository, never()).upsertAll(anyList());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void fetchesAndSavesTodaysSofiaBulletinWhenThereIsNoReadingForToday(boolean hasOlderReading) throws IOException {
        when(repository.findLastUpdated())
                .thenReturn(hasOlderReading ? Optional.of(DEFAULT_ZONE_TODAY) : Optional.empty());
        Bulletin parsed = new Bulletin(SOFIA_TODAY, null, "ISKA", 502_000_000, 22_697, null, Bulletin.Trend.UP);
        DailyDamData converted = DailyDamData.builder().date(SOFIA_TODAY).level(502_000_000).build();
        when(client.getBulletin(uriBuilder.buildUrl(SOFIA_TODAY))).thenReturn(DOCUMENT);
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
        Bulletin missing = new Bulletin(SOFIA_TODAY, null, "ISKA", null, 2_000, null, Bulletin.Trend.UP);
        Bulletin zero = new Bulletin(SOFIA_TODAY, null, "TICH", 0, null, null, null);
        DailyDamData convertedMissing = DailyDamData.builder().date(SOFIA_TODAY).inflow(2_000).build();
        DailyDamData convertedZero = DailyDamData.builder().date(SOFIA_TODAY).level(0).build();
        when(client.getBulletin(uriBuilder.buildUrl(SOFIA_TODAY))).thenReturn(DOCUMENT);
        when(processor.process(eq(uriBuilder.getFilename(SOFIA_TODAY)), any(InputStream.class)))
                .thenReturn(List.of(missing, zero));
        when(converter.convert(missing)).thenReturn(convertedMissing);
        when(converter.convert(zero)).thenReturn(convertedZero);

        inserter.addTodayData();

        verify(repository).upsertAll(List.of(convertedMissing, convertedZero));
    }

    @Test
    void makesNoWritesWhenTodaysBulletinIsMissing() {
        when(client.getBulletin(uriBuilder.buildUrl(SOFIA_TODAY))).thenThrow(mock(FeignException.NotFound.class));

        inserter.addTodayData();

        verifyNoInteractions(processor, converter);
        verify(repository, never()).upsertAll(anyList());
    }

    @Test
    void makesNoWritesWhenTodaysBulletinCannotBeParsed() {
        when(client.getBulletin(uriBuilder.buildUrl(SOFIA_TODAY))).thenReturn(DOCUMENT);
        when(processor.process(eq(uriBuilder.getFilename(SOFIA_TODAY)), any(InputStream.class)))
                .thenThrow(new IllegalArgumentException("Invalid bulletin"));

        inserter.addTodayData();

        verifyNoInteractions(converter);
        verify(repository, never()).upsertAll(anyList());
    }

    @Test
    void reconcilesSevenDaysFromTheDefaultZoneDateDespiteInvalidAndMissingBulletins() {
        LocalDate correctedDate = DEFAULT_ZONE_TODAY.minusDays(2);
        Bulletin corrected = new Bulletin(correctedDate, null, "ISKA", 503_000_000, null, null, Bulletin.Trend.UP);
        DailyDamData converted = DailyDamData.builder().date(correctedDate).level(503_000_000).build();
        doThrow(mock(FeignException.NotFound.class)).when(client).getBulletin(any(URI.class));
        doReturn(DOCUMENT).when(client).getBulletin(uriBuilder.buildUrl(DEFAULT_ZONE_TODAY));
        doReturn(DOCUMENT).when(client).getBulletin(uriBuilder.buildUrl(correctedDate));
        when(processor.process(eq(uriBuilder.getFilename(DEFAULT_ZONE_TODAY)), any(InputStream.class)))
                .thenThrow(new IllegalArgumentException("Invalid bulletin"));
        when(processor.process(eq(uriBuilder.getFilename(correctedDate)), any(InputStream.class)))
                .thenReturn(List.of(corrected));
        when(converter.convert(corrected)).thenReturn(converted);

        inserter.reconcileLastWeek();

        ArgumentCaptor<URI> requestedUrls = ArgumentCaptor.forClass(URI.class);
        verify(client, times(7)).getBulletin(requestedUrls.capture());
        List<URI> urls = requestedUrls.getAllValues();
        for (int daysAgo = 0; daysAgo < urls.size(); daysAgo++) {
            LocalDate expectedDate = DEFAULT_ZONE_TODAY.minusDays(daysAgo);
            assertThat(urls.get(daysAgo)).isEqualTo(uriBuilder.buildUrl(expectedDate));
        }

        var processingOrder = inOrder(processor, repository);
        processingOrder.verify(processor)
                .process(eq(uriBuilder.getFilename(DEFAULT_ZONE_TODAY)), any(InputStream.class));
        processingOrder.verify(repository).upsertAll(List.of(converted));
    }
}
