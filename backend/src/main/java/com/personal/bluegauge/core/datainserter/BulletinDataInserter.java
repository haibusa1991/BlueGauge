package com.personal.bluegauge.core.datainserter;

import com.personal.bluegauge.base.Bulletin;
import com.personal.bluegauge.base.BulletinProcessor;
import com.personal.bluegauge.external.MoewClient;
import com.personal.bluegauge.external.MoewUriBuilder;
import com.personal.bluegauge.persistence.entities.DailyDamData;
import com.personal.bluegauge.persistence.repositories.DailyDamDataRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class BulletinDataInserter {

	private final DailyDamDataRepository dailyDamDataRepository;
	private final MoewClient moewClient;
	private final MoewUriBuilder uriBuilder;
	private final BulletinProcessor bulletinProcessor;
	private final BulletinToDailyDamDataConverter bulletinToDailyDamDataConverter;

	public void upsertData(LocalDate date, String jobId) {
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
