package com.personal.bluegauge.parser;

import org.springframework.stereotype.Component;

@Component
public class DamParser {

    public Dam parseDam(String[] rawInfo) {
//
//        number, nullable
//        basinAgency, present
//        name, multiple words
//        totalVolume
//        deadVolume
//        presentVolume
//        totalVolumePercentage
//        totalUsableVolume
//        totalUsableVolumePercentage
//        inflow, nullable
//        outflow, nullable
//        tendency

//1 БДДР Искър 655,252 87,200 531,097 81,05% 443,897 67,74% 31,916 8,727 ↑

        return Dam.builder().build();
    }
}
