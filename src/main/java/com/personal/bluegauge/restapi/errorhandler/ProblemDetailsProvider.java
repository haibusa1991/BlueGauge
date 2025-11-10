package com.personal.bluegauge.restapi.errorhandler;

import com.personal.bluegauge.restapi.errorhandler.exceptions.BusinessException;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ProblemDetailsProvider {

    public ProblemDetail getProblemDetail(BusinessException exception) {

        Map<String, Object> problemDetails = Map.of("type", "problem type",
                "title",exception.getErrorCode(),
                "instance","problem instance",
                "detail","problem detail");

        ProblemDetail problemDetail = ProblemDetail
                .forStatus(exception.getHttpStatus());

        problemDetail.setProperties(problemDetails);

        return problemDetail;
    }
}
