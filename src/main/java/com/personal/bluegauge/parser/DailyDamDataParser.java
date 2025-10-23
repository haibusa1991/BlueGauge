package com.personal.bluegauge.parser;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Component
public class DailyDamDataParser {

    public DailyDamData parseDam(String[] rawInfo) {
        String[] sanitizedData = Arrays.stream(rawInfo)
                .map(rawData -> rawData.replace(",", ""))
                .map(rawData -> rawData.replace("%", ""))
                .toArray(String[]::new);

        List<String> nameParts = new ArrayList<>();
        Integer offset = 2; //offset starts from 2 because first two columns are ignored

        for (int i = offset; i < rawInfo.length; i++) {
            String column = sanitizedData[i];
            try {
                offset++;
                Integer.parseInt(column);
                break;
            } catch (NumberFormatException e) {
                nameParts.add(column);
            }
        }

        Integer presentVolume = Integer.parseInt(sanitizedData[offset + 1]);
        Integer inflow = tryParseInteger(offset + 5 >= sanitizedData.length ? null : sanitizedData[offset + 5]);
        Integer outflow = tryParseInteger(offset + 6 >= sanitizedData.length ? null : sanitizedData[offset + 6]);

        return DailyDamData.builder()
                .name(String.join(" ", nameParts))
                .presentVolume(presentVolume)
                .inflow(inflow)
                .outflow(outflow)
                .build();
    }

    private Integer tryParseInteger(String value) {
        if (value == null) {
            return null;
        }

        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
