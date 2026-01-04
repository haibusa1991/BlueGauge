package com.personal.bluegauge.restapi.errorhandler.components;

import com.personal.bluegauge.restapi.errorhandler.exceptions.ValidationException;
import jakarta.validation.ConstraintViolation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;
import java.util.stream.Collectors;

import static com.personal.bluegauge.restapi.errorhandler.ApiErrorCodes.ERROR_CODE_LABEL;
import static com.personal.bluegauge.restapi.errorhandler.ApiErrorCodes.INPUT_CONSTRAINT_VIOLATION;

@Component
public class ValidationErrorHandler extends BaseErrorHandlerComponent {

    @Override
    public ProblemDetail handle(Throwable throwable) {

        if (throwable instanceof MethodArgumentNotValidException validationException) {


            List<String> errors = validationException
                    .getBindingResult()
                    .getAllErrors()
                    .stream()
                    .map(error -> error.unwrap(ConstraintViolation.class))
                    .map(violation -> violation.getPropertyPath().toString() + " " + violation.getMessage())
                    .toList();

            ProblemDetail problemDetail = ProblemDetail
                    .forStatusAndDetail(HttpStatus.BAD_REQUEST, String.join("; ", errors));
            problemDetail.setProperty(ERROR_CODE_LABEL, INPUT_CONSTRAINT_VIOLATION);

            return problemDetail;
        }

        if(throwable instanceof MethodArgumentTypeMismatchException validationException){
            String message = String.format("Field '%s' is wrong format", validationException.getPropertyName());


            ProblemDetail problemDetail = ProblemDetail
                    .forStatusAndDetail(HttpStatus.BAD_REQUEST, message);
            problemDetail.setProperty(ERROR_CODE_LABEL, INPUT_CONSTRAINT_VIOLATION);

            return problemDetail;
        }

        return getNext().handle(throwable);
    }
}
