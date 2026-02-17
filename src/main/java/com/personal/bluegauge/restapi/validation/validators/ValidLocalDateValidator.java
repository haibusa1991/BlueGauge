package com.personal.bluegauge.restapi.validation.validators;

import com.personal.bluegauge.restapi.validation.annotations.ValidLocalDate;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import static com.personal.bluegauge.restapi.configuration.DateFormat.DATE_PATTERN;

public class ValidLocalDateValidator implements ConstraintValidator<ValidLocalDate, String> {

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		try {
			LocalDate.parse(value, DateTimeFormatter.ofPattern(DATE_PATTERN));
			return true;
		} catch (Exception ignored) {

		}

		return false;
	}
}
