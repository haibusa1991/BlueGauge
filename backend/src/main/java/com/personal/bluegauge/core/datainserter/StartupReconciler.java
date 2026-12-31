package com.personal.bluegauge.core.datainserter;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "bluegauge.reconcile-on-startup", havingValue = "true")
public class StartupReconciler {
	private final ReconciliationDataInserter reconciliationDataInserter;

	@EventListener(ApplicationReadyEvent.class)
	public void reconcileOnStartup() {
		reconciliationDataInserter.reconcile();
	}
}