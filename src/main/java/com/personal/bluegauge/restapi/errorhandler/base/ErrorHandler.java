package com.personal.bluegauge.restapi.errorhandler.base;


import org.springframework.http.ProblemDetail;

public interface ErrorHandler {

    ProblemDetail handle(Throwable throwable);
}
