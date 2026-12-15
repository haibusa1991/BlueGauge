package com.personal.bluegauge.restapi.validation.validators;

import com.personal.bluegauge.restapi.validation.annotations.ValidDateRange;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import static com.personal.bluegauge.restapi.configuration.DateFormat.DATE_PATTERN;
import static com.personal.bluegauge.restapi.configuration.RestApiRoutes.DAM;

public class ValidDateRangeValidator implements ConstraintValidator<ValidDateRange, Object> {
	private String startDateFieldName;
	private String endDateFieldName;


	@Override
	public void initialize(ValidDateRange constraintAnnotation) {
		startDateFieldName = constraintAnnotation.startDateField();
		endDateFieldName = constraintAnnotation.endDateField();
	}

	@Override
	public boolean isValid(Object value, ConstraintValidatorContext context) {
		DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern(DATE_PATTERN);

		context.disableDefaultConstraintViolation();
		context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
				.addPropertyNode(DAM)
				.addConstraintViolation();

		try {
			Field startDateField = value.getClass().getDeclaredField(startDateFieldName);
			startDateField.setAccessible(true);
			String startDateValue = (String) startDateField.get(value);

			Field endDateField = value.getClass().getDeclaredField(endDateFieldName);
			endDateField.setAccessible(true);
			String endDateValue = (String) endDateField.get(value);

			LocalDate startDate = LocalDate.parse(startDateValue, FORMATTER);
			LocalDate endDate = LocalDate.parse(endDateValue, FORMATTER);

			return endDate.isAfter(startDate);

		} catch (Exception ignored) {
			return false;
		}
	}
}
