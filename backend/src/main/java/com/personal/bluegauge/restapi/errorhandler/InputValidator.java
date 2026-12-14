package com.personal.bluegauge.restapi.errorhandler;

import com.personal.bluegauge.restapi.errorhandler.exceptions.ValidationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class InputValidator {

	private final Validator validator;

	public <T> void validate(T input) {
		Map<String, String> violations = validator
				.validate(input)
				.stream()
				.map(violation -> Map.entry(violation.getPropertyPath().toString(), violation.getMessage()))
				.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

		if (!violations.isEmpty()) {
			throw new ValidationException(violations);
		}
	}
}
