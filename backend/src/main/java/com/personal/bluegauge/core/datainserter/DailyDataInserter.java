package com.personal.bluegauge.core.datainserter;

import com.personal.bluegauge.persistence.repositories.DailyDamDataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class DailyDataInserter {
	private final DailyDamDataRepository dailyDamDataRepository;
	private final BulletinDataInserter bulletinDataInserter;
	private final Clock clock;

	@Scheduled(cron = "0 0 8-20 * * MON-FRI", zone = "${bluegauge.timezone}")
	public void insertDailyData() {
		String jobId = UUID.randomUUID().toString();

		log.debug("{}: Started adding today's bulletin data", jobId);

		LocalDate todayDate = LocalDate.now(clock);
		Optional<LocalDate> lastUpdated = dailyDamDataRepository.findLastUpdated();

		if (lastUpdated.isPresent() && lastUpdated.get().equals(todayDate)) {
			log.debug("{}: Today's bulletin data is already present. Finished adding today's bulletin data", jobId);
			return;
		}

		bulletinDataInserter.upsertData(todayDate, jobId);

		log.debug("{}: Finished adding today's bulletin data", jobId);
	}
}
