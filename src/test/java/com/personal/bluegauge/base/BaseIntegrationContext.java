package com.personal.bluegauge.base;

import com.personal.bluegauge.application.BlueGaugeApplication;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

@SpringBootTest(classes = BlueGaugeApplication.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class BaseIntegrationContext extends BaseTestContainerContext {

    @Autowired
    protected ApplicationContext applicationContext;
}
