package com.personal.bluegauge.persistence.repositories;

import com.personal.bluegauge.persistence.entities.DamDailyData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DamDailyDataRepository extends JpaRepository<DamDailyData, UUID> {
}
