package com.personal.bluegauge.persistence.enumeration;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

@Getter
@AllArgsConstructor
public enum BasinCode {
    BDDR("БДДР"),
    BDCHR("БДЧР"),
    BDIBR("БДИБР"),
    BDZBR("БДЗБР");

    private final String localizedCode;

    public static Optional<BasinCode> getByLocalizedCode(String localizedCode) {
        if (localizedCode == null) {
            return Optional.empty();
        }

        String normalized = localizedCode.trim();

        return Arrays.stream(values())
                .filter(basinCode -> basinCode
                        .getLocalizedCode()
                        .equalsIgnoreCase(normalized))
                .findFirst();
    }
}
