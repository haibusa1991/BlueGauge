package com.personal.bluegauge.restapi.errorhandler.components;

import com.personal.bluegauge.restapi.errorhandler.ProblemDetailsProvider;
import com.personal.bluegauge.restapi.errorhandler.exceptions.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BusinessErrorHandler extends BaseErrorHandlerComponent {
    private final ProblemDetailsProvider problemDetailsProvider;

    @Override
    public ProblemDetail handle(Throwable throwable) {

        if (!(throwable instanceof BusinessException businessException)) {
            return getNext().handle(throwable);
        }

        return problemDetailsProvider.getProblemDetail(businessException);
    }
}
