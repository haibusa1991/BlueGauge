package com.personal.bluegauge.restapi.errorhandler.exceptions;

import jakarta.validation.ConstraintViolation;
import lombok.Getter;

import java.util.Set;

@Getter
public class ValidationException extends RuntimeException {
    private final Set<ConstraintViolation<?>> violations;

    public <T> ValidationException(Set<ConstraintViolation<T>> violations) {
        this.violations = (Set<ConstraintViolation<?>>) (Set<?>) violations;
    }
}
