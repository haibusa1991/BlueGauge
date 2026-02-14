package com.personal.bluegauge.restapi.errorhandler;

import com.personal.bluegauge.restapi.errorhandler.exceptions.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;

@Component
public class ProblemDetailsProvider {

    @Value("${application.problem.url:https://bluegauge.com/problems/}")
    private String applicationProblemUrl;

    public ProblemDetail getProblemDetail(BusinessException exception) {

        Map<String, Object> problemDetails = Map.of("type", applicationProblemUrl + exception.getErrorCode().toLowerCase().replace("_", "-"),
                "title", exception.getErrorCode(),
                "instance", getUri(),
                "detail", exception.getMessage(),
                "traceId", "traceId goes here");

        ProblemDetail problemDetail = ProblemDetail
                .forStatus(exception.getHttpStatus());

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
