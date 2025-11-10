package com.personal.bluegauge.restapi.operations.v1.getdamdata;

import com.personal.bluegauge.restapi.base.ProcessorOutput;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class GetDamDataResult implements ProcessorOutput {

    private String damData;
}
