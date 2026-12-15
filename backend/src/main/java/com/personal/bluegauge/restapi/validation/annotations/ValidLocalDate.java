package com.personal.bluegauge.restapi.validation.annotations;

import com.personal.bluegauge.restapi.validation.validators.ValidLocalDateValidator;
import jakarta.validation.Constraint;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidLocalDateValidator.class)
public @interface ValidLocalDate {
	String message() default "{ValidLocalDate.message}";

	Class<?>[] groups() default {};

	Class<?>[] payload() default {};
}
