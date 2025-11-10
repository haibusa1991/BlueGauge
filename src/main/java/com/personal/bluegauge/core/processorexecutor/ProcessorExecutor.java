package com.personal.bluegauge.core.processorexecutor;

import com.personal.bluegauge.restapi.base.Processor;
import com.personal.bluegauge.restapi.base.ProcessorInput;
import com.personal.bluegauge.restapi.base.ProcessorOutput;
import com.personal.bluegauge.restapi.errorhandler.exceptions.ValidationException;
import jakarta.validation.ConstraintViolation;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class ProcessorExecutor {
    private final InputValidator inputValidator;

    public <O extends ProcessorOutput, I extends ProcessorInput, P extends Processor<O, I>> O execute(I input, P processor) {
        Set<ConstraintViolation<I>> violations = inputValidator.validate(input);

        if (!violations.isEmpty()) {
            throw new ValidationException(violations);
        }

        return processor.execute(input);
    }
}
