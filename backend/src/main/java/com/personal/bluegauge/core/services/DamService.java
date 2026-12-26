package com.personal.bluegauge.core.services;

import com.personal.bluegauge.persistence.enumeration.DamCode;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface DamService {

	/**
	 * Returns the date of the most recent parsed and persisted bulletin.
	 *
	 * @return a map containing the last update
	 */
	LocalDate getLastDataUpdate();

	/**
	 * Returns the codes of all available dams stored in the database.
	 *
	 * @return a list of unique dam codes
	 */
	List<String> getDamCodes();

	/**
	 * Retrieves dam data for the specified dam codes and date range.
	 *
	 * @param damCodes the codes of the dams to retrieve data for
	 * @param from the start date of the period
	 * @param to the end date of the period
	 * @return a map of dam codes to their corresponding data for the specified period
	 */
	Map<DamCode, DamData> getDamData(List<String> damCodes, LocalDate from, LocalDate to);
}
