package com.personal.bluegauge.persistence.repositories;

import com.personal.bluegauge.persistence.entities.Dam;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DamRepository extends JpaRepository<Dam, UUID> {
}
