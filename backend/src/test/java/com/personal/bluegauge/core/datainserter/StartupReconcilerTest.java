package com.personal.bluegauge.core.datainserter;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class StartupReconcilerTest {

    private final ReconciliationDataInserter reconciliation = mock(ReconciliationDataInserter.class);
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(StartupReconciler.class)
            .withBean(ReconciliationDataInserter.class, () -> reconciliation);

    @Test
    void leavesStartupReconciliationDisabledByDefault() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(StartupReconciler.class));
    }

    @Test
    void reconcilesWhenTheApplicationIsReadyAndStartupReconciliationIsEnabled() {
        contextRunner.withPropertyValues("bluegauge.reconcile-on-startup=true").run(context -> {
            assertThat(context).hasSingleBean(StartupReconciler.class);
            verifyNoInteractions(reconciliation);

            var application = new SpringApplication(StartupReconciler.class);
            context.publishEvent(new ApplicationReadyEvent(application, new String[0],
                    context.getSourceApplicationContext(), Duration.ZERO));

            verify(reconciliation).reconcile();
        });
    }
}
