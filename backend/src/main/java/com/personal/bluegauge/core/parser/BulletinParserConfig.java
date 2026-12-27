package com.personal.bluegauge.core.parser;

import com.personal.bluegauge.DocBulletinProcessor;
import com.personal.bluegauge.base.BulletinProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BulletinParserConfig {

	@Bean
	public BulletinProcessor getDocProcessor() {
		return new DocBulletinProcessor();
	}
}
