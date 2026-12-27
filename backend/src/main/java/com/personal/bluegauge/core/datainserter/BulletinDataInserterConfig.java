package com.personal.bluegauge.core.datainserter;

import com.personal.bluegauge.DocBulletinProcessor;
import com.personal.bluegauge.base.BulletinProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BulletinDataInserterConfig {

	@Bean
	public BulletinProcessor getDocProcessor() {
		return new DocBulletinProcessor();
	}
}
