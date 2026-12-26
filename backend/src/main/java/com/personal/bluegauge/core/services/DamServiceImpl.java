package com.personal.bluegauge.core.services;

import com.personal.bluegauge.persistence.enumeration.DamCode;
import com.personal.bluegauge.persistence.repositories.DailyDamDataRepository;
import com.personal.bluegauge.persistence.repositories.DamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DamServiceImpl implements DamService {
    private final DamRepository damRepository;
    private final DailyDamDataRepository dailyDamDataRepository;

    @Override
    public LocalDate getLastDataUpdate() {
        return dailyDamDataRepository
                .findLastUpdated()
                .orElseThrow();
    }

    @Override
    public List<String> getDamCodes() {
        return damRepository
                .findAllDamCodes();
    }

    @Override
    public Map<DamCode, DamData> getDamData(List<String> damCodes, LocalDate from, LocalDate to) {
        return Map.of();
    }
}
