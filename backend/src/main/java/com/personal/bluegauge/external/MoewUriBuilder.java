package com.personal.bluegauge.external;

import org.springframework.stereotype.Component;

import java.net.URI;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Component
public class MoewUriBuilder {

	private final String BULLETIN_DIRECTORY =
			"https://www.moew.government.bg/static/media/ups/tiny/Water%20Daily%20Bulletin/";
	private final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("ddMMuuuu");
	private final String BULLETIN_SUFFIX =  "_Bulletin_Daily.doc";

	public URI buildUrl(LocalDate date) {
		return URI.create(BULLETIN_DIRECTORY + FILE_DATE.format(date) + BULLETIN_SUFFIX);
	}

	public String getFilename(LocalDate date) {
		return FILE_DATE.format(date) + BULLETIN_SUFFIX;
	}
}
