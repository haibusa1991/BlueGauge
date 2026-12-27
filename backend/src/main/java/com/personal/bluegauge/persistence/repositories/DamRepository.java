package com.personal.bluegauge.persistence.repositories;

import com.personal.bluegauge.persistence.entities.Dam;
import com.personal.bluegauge.persistence.enumeration.DamCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DamRepository extends JpaRepository<Dam, DamCode> {

	@Query("""
			SELECT dam.code
			FROM Dam dam
			""")
	List<String> findAllDamCodes();


}
