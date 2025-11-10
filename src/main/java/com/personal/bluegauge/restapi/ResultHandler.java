package com.personal.bluegauge.restapi;

import com.personal.bluegauge.restapi.base.ProcessorOutput;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
public class ResultHandler {

    public <R extends ProcessorOutput> ResponseEntity<R> handle(R result) {
        return handle(result, HttpStatus.OK);
    }

    public <R extends ProcessorOutput> ResponseEntity<R> handle(R result, HttpStatus status) {
        return new ResponseEntity<>(result, status);
    }
}
