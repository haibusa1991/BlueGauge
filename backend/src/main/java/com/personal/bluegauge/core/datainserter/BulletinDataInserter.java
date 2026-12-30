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
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

@Slf4j
@Component
@RequiredArgsConstructor
public class BulletinDataInserter {
	private final String TIMEZONE = "Europe/Sofia";
	private final DailyDamDataRepository dailyDamDataRepository;
	private final MoewClient moewClient;
	private final MoewUriBuilder uriBuilder;
	private final BulletinProcessor bulletinProcessor;
	private final BulletinToDailyDamDataConverter bulletinToDailyDamDataConverter;

	@Scheduled(cron = "0 0 8-20 * * MON-FRI", zone = TIMEZONE)
	public void addTodayData() {
		String jobId = UUID.randomUUID().toString();

		log.debug("{}: Started adding today's bulletin data", jobId);

		LocalDate todayDate = LocalDate.now(ZoneId.of(TIMEZONE));
		Optional<LocalDate> lastUpdated = dailyDamDataRepository.findLastUpdated();

		if (lastUpdated.isPresent() && lastUpdated.get().equals(todayDate)) {
			log.debug("{}: Today's bulletin data is already present. Finished adding today's bulletin data", jobId);
			return;
		}

		upsertData(todayDate, jobId);

		log.debug("{}: Finished adding today's bulletin data", jobId);
	}

	@Async
	@Scheduled(cron = "0 0 23 * * SUN", zone = TIMEZONE)
	@EventListener(ApplicationReadyEvent.class)
	public void reconcileLastWeek() {
		String jobId = UUID.randomUUID().toString();

		log.debug("{}: Data reconcile has started", jobId);

		LocalDate todayDate = LocalDate.now();

		IntStream.range(0, 7)
				.mapToObj(todayDate::minusDays)
				.forEach(date -> upsertData(date, jobId));

		log.debug("{}: Data reconcile has finished", jobId);
	}

	private void upsertData(LocalDate date, String jobId) {
		try {
			URI todayUri = uriBuilder.buildUrl(date);
			String filename = uriBuilder.getFilename(date);

			log.debug("{}: Downloading bulletin for {}", jobId, date);
			byte[] downloadedBulletin = moewClient.getBulletin(todayUri);

			log.debug("{}: Converting bulletin for {}", jobId, date);
			List<Bulletin> bulletins = bulletinProcessor.process(filename, new ByteArrayInputStream(downloadedBulletin));

			List<DailyDamData> list = bulletins
					.stream()
					.map(bulletinToDailyDamDataConverter::convert)
					.toList();

			log.debug("{}: Persisting bulletin data for {}", jobId, date);
			dailyDamDataRepository.upsertAll(list);

			log.debug("{}: Data for {} persisted successfully", jobId, date);

		} catch (FeignException.NotFound e) {
			log.debug("{}: Bulletin for {} is not available", jobId, date);
		} catch (Exception e) {
			log.error("{}: Failed to upsert data for {}: {}", jobId, date, e.getMessage());
		}
	}
}
