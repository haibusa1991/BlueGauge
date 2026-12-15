package com.personal.bluegauge.restapi.errorhandler;

import com.personal.bluegauge.restapi.errorhandler.exceptions.ValidationException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@RequiredArgsConstructor
public class ControllerAdvisor {
	private final ProblemDetailsProvider problemDetailsProvider;

	@ExceptionHandler(ValidationException.class)
	public ProblemDetail handleConstraintViolation(ValidationException e) {
		return problemDetailsProvider.getProblemDetail(e);
	}
}
