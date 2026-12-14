package com.personal.bluegauge.restapi.errorhandler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.personal.bluegauge.restapi.errorhandler.exceptions.ValidationException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;

import static com.personal.bluegauge.restapi.errorhandler.ApiErrorCodes.INPUT_CONSTRAINT_VIOLATION;

@Component
@RequiredArgsConstructor
public class ProblemDetailsProvider {

	@Value("${application.problem.url:https://bluegauge.com/problems/}")
	private String applicationProblemUrl;

	private final ObjectMapper objectMapper;

	public ProblemDetail getProblemDetail(ValidationException exception) {

		String type = applicationProblemUrl + HttpStatus.BAD_REQUEST
				.getReasonPhrase()
				.toLowerCase()
				.replace(" ", "-");

		String errors;
		try {
			errors = objectMapper.writeValueAsString(exception.getViolations());
		} catch (Exception e) {
			errors = "{}";
		}

		Map<String, Object> problemDetails = Map.of("type", type,
				"title", HttpStatus.BAD_REQUEST.getReasonPhrase(),
				"instance", getUri(),
				"detail", "One or more fields are invalid.",
				"traceId", "traceId goes here",
				"errors", errors,
				"errorCode", INPUT_CONSTRAINT_VIOLATION);

		ProblemDetail problemDetail = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);

		problemDetail.setProperties(problemDetails);

		return problemDetail;
	}


	private String getUri() {
		RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
		if (requestAttributes instanceof ServletRequestAttributes attributes) {
			return attributes.getRequest().getRequestURI();
		}

		return "";
	}
}
