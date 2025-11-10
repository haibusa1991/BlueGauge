package com.personal.bluegauge.core.processorexecutor;

import com.personal.bluegauge.restapi.base.ProcessorInput;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class InputValidator {

    private final Validator validator;

    <T extends ProcessorInput> Set<ConstraintViolation<T>> validate(T input) {
        return validator.validate(input);
    }
}
