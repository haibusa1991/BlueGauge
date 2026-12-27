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
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

@Slf4j
@Component
@RequiredArgsConstructor
public class BulletinDataInserter {
	private final DailyDamDataRepository dailyDamDataRepository;
	private final MoewClient moewClient;
	private final MoewUriBuilder uriBuilder;
	private final BulletinProcessor bulletinProcessor;
	private final BulletinToDailyDamDataConverter bulletinToDailyDamDataConverter;

	@Scheduled(cron = "0 0 8-20 * * MON-FRI")
	public void addTodayData(){

		LocalDate todayDate = LocalDate.now();
		Optional<LocalDate> lastUpdated = dailyDamDataRepository.findLastUpdated();

		if(lastUpdated.isPresent() && lastUpdated.get().equals(todayDate)) {
			return;
		}

		upsertData(todayDate);
	}

	@Async
	@Scheduled(cron = "0 0 23 * * SUN")
	@EventListener(ApplicationReadyEvent.class)
	public void reconcileLastWeek() {
		LocalDate todayDate = LocalDate.now();

		IntStream.range(0, 7)
				.mapToObj(todayDate::minusDays)
				.forEach(this::upsertData);
	}

	private void upsertData(LocalDate date) {
		try {
			URI todayUri = uriBuilder.buildUrl(date);
			String filename = uriBuilder.getFilename(date);

			byte[] downloadedBulletin = moewClient.getBulletin(todayUri);
			List<Bulletin> bulletins = bulletinProcessor.process(filename, new ByteArrayInputStream(downloadedBulletin));

			List<DailyDamData> list = bulletins
					.stream()
					.map(bulletinToDailyDamDataConverter::convert)
					.toList();

			dailyDamDataRepository.upsertAll(list);

		} catch (FeignException.NotFound e) {
			log.debug("bulletin not available");
		} catch (Exception e) {
			log.error(e.getMessage());
		}
	}
}
