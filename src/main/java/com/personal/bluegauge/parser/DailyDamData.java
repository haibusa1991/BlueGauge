package com.personal.bluegauge.parser;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailyDamData {
    private String name;
    private Integer presentVolume;
    private Integer inflow;
    private Integer outflow;
}
