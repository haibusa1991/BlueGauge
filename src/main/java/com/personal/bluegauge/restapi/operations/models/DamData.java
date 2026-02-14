package com.personal.bluegauge.restapi.operations.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Builder(toBuilder = true)
@AllArgsConstructor
public class DamData {

    private String basinCode;
    private String damName;
    private Integer totalVolume;
    private Integer deadVolume;
    private List<DailyData> dailyData;
}
