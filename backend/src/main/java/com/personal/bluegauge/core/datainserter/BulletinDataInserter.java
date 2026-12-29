package com.personal.bluegauge.core.datainserter;

import com.personal.bluegauge.base.Bulletin;
import com.personal.bluegauge.base.BulletinProcessor;
import com.personal.bluegauge.external.MoewUriBuilder;
import com.personal.bluegauge.external.MoewClient;
import com.personal.bluegauge.persistence.entities.DailyDamData;
import com.personal.bluegauge.persistence.repositories.DailyDamDataRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

@Slf4j
@Component
@RequiredArgsConstructor
public class BulletinDataInserter {
	private static final String JOB_CONTEXT = "bulletinDataInserterJob";

	private final DailyDamDataRepository dailyDamDataRepository;
	private final MoewClient moewClient;
	private final MoewUriBuilder uriBuilder;
	private final BulletinProcessor bulletinProcessor;
	private final BulletinToDailyDamDataConverter bulletinToDailyDamDataConverter;

	@Scheduled(cron = "0 0 8-20 * * MON-FRI")
	public void addTodayData(){
		String job = "[addTodayData jobId=" + UUID.randomUUID() + "]";
		try (var ignored = MDC.putCloseable(JOB_CONTEXT, job)) {
			log.debug("{} Checking for today's bulletin", job);

			LocalDate todayDate = LocalDate.now();
			Optional<LocalDate> lastUpdated = dailyDamDataRepository.findLastUpdated();

			if(lastUpdated.isPresent() && lastUpdated.get().equals(todayDate)) {
				log.debug("{} Today's bulletin data is already present", job);
				return;
			}

			upsertData(todayDate);
		}
	}

	@Async
	@Scheduled(cron = "0 0 23 * * SUN")
	@EventListener(ApplicationReadyEvent.class)
	public void reconcileLastWeek() {
		String job = "[reconcileLastWeek jobId=" + UUID.randomUUID() + "]";
		try (var ignored = MDC.putCloseable(JOB_CONTEXT, job)) {
			log.debug("{} Data reconcile has started", job);

			LocalDate todayDate = LocalDate.now();

			IntStream.range(0, 7)
					.mapToObj(todayDate::minusDays)
					.forEach(this::upsertData);

			log.debug("{} Data reconcile has finished", job);
		}
	}

	private void upsertData(LocalDate date) {
		String job = MDC.get(JOB_CONTEXT);
		log.debug("{} Upserting data for {}", job, date);
		try {
			URI todayUri = uriBuilder.buildUrl(date);
			String filename = uriBuilder.getFilename(date);

			log.debug("{} Downloading bulletin for {}", job, date);
			byte[] downloadedBulletin = moewClient.getBulletin(todayUri);

			log.debug("{} Converting bulletin for {}", job, date);
			List<Bulletin> bulletins = bulletinProcessor.process(filename, new ByteArrayInputStream(downloadedBulletin));

			List<DailyDamData> list = bulletins
					.stream()
					.map(bulletinToDailyDamDataConverter::convert)
					.toList();

			log.debug("{} Persisting bulletin data for {}", job, date);
			dailyDamDataRepository.upsertAll(list);
			log.debug("{} Data for {} persisted successfully", job, date);

		} catch (FeignException.NotFound e) {
			log.debug("{} Bulletin for {} is not available", job, date);
		} catch (Exception e) {
			log.error("{} Failed to upsert data for {}: {}", job, date, e.getMessage());
		}
	}
}
