package com.personal.bluegauge.persistence.entities;

import com.personal.bluegauge.persistence.enumeration.DamCode;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "dams")
public class Dam {

	@Id
	@Column(name = "code", nullable = false)
	@Enumerated(EnumType.STRING)
	private DamCode code;

	@Column(name = "total_volume", nullable = false)
	private Integer totalVolume;

	@Column(name = "dead_volume", nullable = false)
	private Integer deadVolume;

	@OneToMany(mappedBy = "dam", cascade = CascadeType.ALL)
	private List<DailyDamData> dailyDamsStatuses;

	public boolean addDailyDamStatus(DailyDamData status) {
		status.setDam(this);
		return this.dailyDamsStatuses.add(status);
	}
}
