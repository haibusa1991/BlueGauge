package com.personal.bluegauge.base;

import com.personal.bluegauge.persistence.repositories.DamDailyDataRepository;
import com.personal.bluegauge.persistence.repositories.DamRepository;
import org.springframework.beans.factory.annotation.Autowired;

public class BaseDependencyContext extends BaseTestContainerContext {

    @Autowired
    private DamRepository damRepository;

    @Autowired
    private DamDailyDataRepository damDailyDataRepository;
}
