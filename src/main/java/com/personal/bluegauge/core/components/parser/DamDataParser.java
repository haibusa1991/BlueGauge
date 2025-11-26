package com.personal.bluegauge.core.components.parser;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Component
public class DamDataParser {
//TODO
//   - add handling for inflow/outflow < 1, e.g. 0,205
//   - add handling for dams without number but daily data, e.g. БДИБР Белмекен-Чаира

    public DamData parseDam(String[] rawInfo) {
        String[] sanitizedData = Arrays.stream(rawInfo)
                .map(rawData -> rawData.replace(",", ""))
                .map(rawData -> rawData.replace("%", ""))
                .toArray(String[]::new);

        List<String> nameParts = new ArrayList<>();
        int offset = 2; //offset starts from 2 because first two columns are ignored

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

        return DamData.builder()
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
