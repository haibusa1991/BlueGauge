package com.personal.bluegauge.core.services;

import com.personal.bluegauge.persistence.repositories.DailyDamDataRepository;
import com.personal.bluegauge.persistence.repositories.DamRepository;
import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DamServiceImplTest {
    @Test
    void throwsWhenNoReadingDateExists() {
        DailyDamDataRepository dailyDamDataRepository = mock(DailyDamDataRepository.class);
        when(dailyDamDataRepository.findLastUpdated()).thenReturn(Optional.empty());
        DamService damService = new DamServiceImpl(mock(DamRepository.class), dailyDamDataRepository);

        assertThrows(NoSuchElementException.class, damService::getLastDataUpdate);
    }
}
