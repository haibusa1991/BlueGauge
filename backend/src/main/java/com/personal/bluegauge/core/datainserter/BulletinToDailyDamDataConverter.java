package com.personal.bluegauge.core.datainserter;

import com.personal.bluegauge.base.Bulletin;
import com.personal.bluegauge.persistence.entities.Dam;
import com.personal.bluegauge.persistence.entities.DailyDamData;
import com.personal.bluegauge.persistence.enumeration.DamCode;
import com.personal.bluegauge.persistence.enumeration.Trend;
import com.personal.bluegauge.persistence.repositories.DamRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class BulletinToDailyDamDataConverter {

    private final DamRepository damRepository;
    private List<Dam> dams;

    @PostConstruct
    private void init(){
        dams = damRepository.findAll();
    }

    public DailyDamData convert(Bulletin bulletin) {
        DamCode damCode = DamCode.valueOf(bulletin.damCode());

        Dam dam = dams
                .stream()
                .filter(currentDam -> currentDam.getCode() == damCode)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No stored dam for code " + damCode));

        Trend trend = Optional
                .ofNullable(bulletin.trend())
                .map(Enum::name)
                .map(Trend::valueOf)
                .orElse(Trend.SIDE);

        return DailyDamData.builder()
                .dam(dam)
                .date(bulletin.date())
                .level(bulletin.levelCubicMetres())
                .inflow(bulletin.averageDailyInflowLitresPerSecond())
                .outflow(bulletin.averageDailyOutflowLitresPerSecond())
                .trend(trend)
                .build();
    }
}
