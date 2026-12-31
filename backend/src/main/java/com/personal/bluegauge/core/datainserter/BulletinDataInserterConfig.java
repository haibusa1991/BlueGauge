package com.personal.bluegauge.core.datainserter;

import com.personal.bluegauge.DocBulletinProcessor;
import com.personal.bluegauge.base.BulletinProcessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class BulletinDataInserterConfig {

	@Bean
	public BulletinProcessor getDocProcessor() {
		return new DocBulletinProcessor();
	}

	@Bean
	public Clock clock(@Value("${bluegauge.timezone}") ZoneId timezone) {
		return Clock.system(timezone);
	}
}
