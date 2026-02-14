package com.personal.bluegauge.restapi.controllers;

import com.personal.bluegauge.core.processorexecutor.ProcessorExecutor;
import com.personal.bluegauge.restapi.ResultHandler;
import com.personal.bluegauge.restapi.operations.v1.getdamdata.GetDamData;
import com.personal.bluegauge.restapi.operations.v1.getdamdata.GetDamDataInput;
import com.personal.bluegauge.restapi.operations.v1.getdamdata.GetDamDataResult;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

import static com.personal.bluegauge.restapi.configuration.RestApiRoutes.DAM_DATA;

@RestController
@RequiredArgsConstructor
public class DamDataController {
    private final ResultHandler resultHandler;
    private final ProcessorExecutor processorExecutor;

    private final GetDamData getDamData;

    @GetMapping(DAM_DATA)
    public ResponseEntity<GetDamDataResult> getDamData(
            @RequestParam("damName") List<String> damName,
            @RequestParam(value = "startDate") LocalDate startDate,
            @RequestParam("endDate") LocalDate endDate) {

        GetDamDataInput input = GetDamDataInput
                .builder()
                .damName(damName)
                .startDate(startDate)
                .endDate(endDate)
                .build();

        return resultHandler.handle(processorExecutor.execute(input, getDamData));
    }
}
