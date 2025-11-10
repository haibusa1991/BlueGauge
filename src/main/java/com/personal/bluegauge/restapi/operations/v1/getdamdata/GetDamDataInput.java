package com.personal.bluegauge.restapi.operations.v1.getdamdata;

import com.personal.bluegauge.restapi.base.ProcessorInput;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class GetDamDataInput implements ProcessorInput {

    private String name;
}
