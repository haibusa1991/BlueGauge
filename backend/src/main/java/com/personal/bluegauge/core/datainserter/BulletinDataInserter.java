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
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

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

		try {
			URI todayUri = uriBuilder.buildUrl(todayDate);
			String filename = uriBuilder.getFilename(todayDate);

			byte[] downloadedBulletin = moewClient.getBulletin(todayUri);
			List<Bulletin> bulletins = bulletinProcessor.process(filename, new ByteArrayInputStream(downloadedBulletin));

			List<DailyDamData> list = bulletins
					.stream()
					.map(bulletinToDailyDamDataConverter::convert)
					.toList();

			dailyDamDataRepository.upsertAll(list);

		} catch (IllegalArgumentException e) {
			log.error(e.getMessage());
		} catch (FeignException.NotFound e) {
			log.debug("bulletin not available");
		}
	}
}
