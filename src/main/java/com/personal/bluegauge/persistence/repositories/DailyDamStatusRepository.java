package com.personal.bluegauge.persistence.repositories;

import com.personal.bluegauge.persistence.entities.DailyDamStatus;
import com.personal.bluegauge.persistence.entities.Dam;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface DailyDamStatusRepository extends JpaRepository<DailyDamStatus, UUID> {

    List<DailyDamStatus> findAllByDamAndDateBetween(Dam dam, LocalDate startDate, LocalDate endDate);
}
