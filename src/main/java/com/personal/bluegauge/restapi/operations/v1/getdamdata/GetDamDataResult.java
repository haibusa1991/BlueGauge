package com.personal.bluegauge.restapi.operations.v1.getdamdata;

import com.personal.bluegauge.restapi.base.ProcessorOutput;
import com.personal.bluegauge.restapi.operations.models.DamData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class GetDamDataResult implements ProcessorOutput {

    private List<DamData> damData;
}
