package com.personal.bluegauge.core.parser;

import com.personal.bluegauge.base.Bulletin;
import com.personal.bluegauge.base.BulletinProcessor;
import com.personal.bluegauge.external.MoewBulletinUrlBuilder;
import com.personal.bluegauge.external.MoewClient;
import com.personal.bluegauge.persistence.entities.DailyDamData;
import com.personal.bluegauge.persistence.repositories.DailyDamDataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.convert.ConversionService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.FileInputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class BulletinParser {
	private final DailyDamDataRepository dailyDamDataRepository;
	private final MoewClient moewClient;
	private final MoewBulletinUrlBuilder urlBuilder;
	private final BulletinProcessor bulletinProcessor;
	private final ConversionService conversionService;

	@Scheduled(cron = "0 0 8-20 * * MON-FRI")
	public void addTodayData(){

		LocalDate todayDate = LocalDate.now();
		Optional<LocalDate> lastUpdated = dailyDamDataRepository.findLastUpdated();

		if(lastUpdated.isPresent() && lastUpdated.get().equals(todayDate)) {
			return;
		}

		String todayUrl = urlBuilder.buildUrl(todayDate);

		FileInputStream downloadedBulletin;

		try {
			downloadedBulletin = moewClient.getBulletin(todayUrl);
			List<Bulletin> bulletins = bulletinProcessor.process("TODO", downloadedBulletin);

			List<DailyDamData> list = bulletins.stream()
					.map(bulletin -> conversionService.convert(bulletin, DailyDamData.class))
					.toList();

			dailyDamDataRepository.saveAll(list);

		} catch (Exception e) { //TODO separate 404 from processing exceptions
			String message = e.getMessage();

			if(message.contains("404")) {
				log.debug("bulletin not available yet");
			}
		}




	}
}
