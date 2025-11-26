package com.personal.bluegauge.base;

import com.personal.bluegauge.application.BlueGaugeApplication;
import com.personal.bluegauge.persistence.repositories.DailyDamStatusRepository;
import com.personal.bluegauge.persistence.repositories.DamRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@ContextConfiguration(classes = BlueGaugeApplication.class)
public abstract class BaseDatabaseTest extends BaseTestContainerContext {
    @Autowired
    protected ApplicationContext applicationContext;

    @Autowired
    protected DamRepository damRepository;

    @Autowired
    protected DailyDamStatusRepository dailyDamStatusRepository;
}
