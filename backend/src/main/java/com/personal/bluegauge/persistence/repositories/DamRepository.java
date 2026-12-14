package com.personal.bluegauge.persistence.repositories;

import com.personal.bluegauge.persistence.entities.Dam;
import com.personal.bluegauge.persistence.enumeration.DamName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DamRepository extends JpaRepository<Dam, UUID> {

    Optional<Dam> findDamByName(DamName name);

    List<Dam> findAllByNameIn(List<DamName> names);
}
