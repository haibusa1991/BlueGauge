package com.personal.bluegauge.restapi.errorhandler.exceptions;

import lombok.Getter;

import java.util.Map;

@Getter
public class ValidationException extends RuntimeException {
	private final Map<String, String> violations;

	public ValidationException(Map<String, String> violations) {
		this.violations = violations;
	}
}
