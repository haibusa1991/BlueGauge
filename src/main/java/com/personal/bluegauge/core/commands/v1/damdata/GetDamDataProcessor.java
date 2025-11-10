package com.personal.bluegauge.core.commands.v1.damdata;

import com.personal.bluegauge.restapi.operations.v1.getdamdata.GetDamData;
import com.personal.bluegauge.restapi.operations.v1.getdamdata.GetDamDataInput;
import com.personal.bluegauge.restapi.operations.v1.getdamdata.GetDamDataResult;
import org.springframework.stereotype.Component;

@Component
public class GetDamDataProcessor implements GetDamData {

    @Override
    public GetDamDataResult execute(GetDamDataInput input) {
        return GetDamDataResult
                .builder()
                .damData(String.format("Hello %s", input.getName()))
                .build();
    }
}
