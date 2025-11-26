package com.personal.bluegauge.context;

import com.personal.bluegauge.base.BaseIntegrationContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

public class IntegrationContextValidationTest extends BaseIntegrationContext {

    @Test
    public void contextLoads() {
        assertNotNull(applicationContext);
    }
}
