package com.personal.bluegauge.persistence.repositories;

import com.personal.bluegauge.persistence.entities.Dam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface DamRepository extends JpaRepository<Dam, UUID> {

	@Query("""
			SELECT dam.code
			FROM Dam dam
			""")
	List<String> findAllDamCodes();


}
