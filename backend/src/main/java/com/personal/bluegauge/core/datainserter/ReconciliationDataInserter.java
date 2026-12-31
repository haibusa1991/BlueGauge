package com.personal.bluegauge.core.datainserter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import java.util.stream.IntStream;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReconciliationDataInserter {
	private final BulletinDataInserter bulletinDataInserter;
	private final Clock clock;

	@Async
	@Scheduled(cron = "0 0 23 * * SUN", zone = "${bluegauge.timezone}")
	public void reconcile() {
		String jobId = UUID.randomUUID().toString();

		log.debug("{}: Data reconcile has started", jobId);

		LocalDate todayDate = LocalDate.now(clock);

		IntStream.range(0, 7)
				.mapToObj(todayDate::minusDays)
				.forEach(date -> bulletinDataInserter.upsertData(date, jobId));

		log.debug("{}: Data reconcile has finished", jobId);
	}
}
