package com.personal.bluegauge;

import com.personal.bluegauge.base.BaseDependencyContext;
import com.personal.bluegauge.persistence.entities.Dam;
import com.personal.bluegauge.persistence.entities.DamDailyData;
import com.personal.bluegauge.persistence.repositories.DamDailyDataRepository;
import com.personal.bluegauge.persistence.repositories.DamRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Transactional
public class DeleteMeTest extends BaseDependencyContext {

    @Autowired
    private DamDailyDataRepository damDailyDataRepository;
    @Autowired
    private DamRepository damRepository;

    @Test
    void contextLoads() {
        DamDailyData data = DamDailyData.builder()
                .date(LocalDate.now())
                .volume(123456)
                .inflow(10)
                .outflow(50)
                .build();

        Dam first = damRepository.findAll().getFirst();
        first.addDailyData(data);

        damRepository.save(first);

        System.out.println();
    }
}
