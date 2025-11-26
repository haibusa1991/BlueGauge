package com.personal.bluegauge.context;

import com.personal.bluegauge.base.BaseDatabaseTest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

public class DatabaseContextValidationTest extends BaseDatabaseTest {

    @Test
    void contextLoads() {
        assertNotNull(applicationContext);
    }
}
