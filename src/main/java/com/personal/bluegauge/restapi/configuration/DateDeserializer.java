package com.personal.bluegauge.restapi.configuration;

import com.personal.bluegauge.restapi.errorhandler.exceptions.ValidationException;
import jakarta.validation.ConstraintViolation;
import org.hibernate.validator.internal.engine.ConstraintViolationImpl;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Set;

@Component
public class DateDeserializer implements Converter<String, LocalDate> {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public LocalDate convert(String source) {

        if (source.isBlank()) {
            return LocalDate.now();
        }

        try {
            return LocalDate.parse(source, FORMATTER);
        } catch (Exception e) {
            ConstraintViolation<LocalDate> violation = ConstraintViolationImpl.forParameterValidation(
                    "Invalid date format. Expected format is 'yyyy-MM-dd'.",
                    null,
                    null,
                    "Invalid date format. Expected format is 'yyyy-MM-dd'.",
                    LocalDate.class,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null
            );

            throw new ValidationException(Set.of(violation));
        }
    }
}
