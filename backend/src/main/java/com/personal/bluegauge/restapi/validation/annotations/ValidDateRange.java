package com.personal.bluegauge.restapi.validation.annotations;

import com.personal.bluegauge.restapi.validation.validators.ValidDateRangeValidator;
import com.personal.bluegauge.restapi.validation.validators.ValidLocalDateValidator;
import jakarta.validation.Constraint;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidDateRangeValidator.class)
public @interface ValidDateRange {
	String message() default "{ValidDateRange.message}";

	Class<?>[] groups() default {};

	Class<?>[] payload() default {};

	String startDateField();

	String endDateField();
}
