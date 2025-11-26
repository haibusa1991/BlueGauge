package com.personal.bluegauge.persistence.repositories;

import com.personal.bluegauge.persistence.entities.DailyDamStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DailyDamStatusRepository extends JpaRepository<DailyDamStatus, UUID> {
}
