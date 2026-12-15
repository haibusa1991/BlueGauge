package com.personal.bluegauge.restapi.converters;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import static com.personal.bluegauge.restapi.configuration.DateFormat.DATE_PATTERN;

@Component
public class StringToLocalDateConverter implements Converter<String, LocalDate> {

	private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern(DATE_PATTERN);

	@Override
	public LocalDate convert(String source) {

		if (source.isBlank()) {
			return LocalDate.now();
		}

		return LocalDate.parse(source, FORMATTER);
	}
}
