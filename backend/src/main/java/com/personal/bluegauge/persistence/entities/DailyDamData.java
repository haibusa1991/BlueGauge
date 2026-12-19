package com.personal.bluegauge.persistence.entities;

import com.personal.bluegauge.persistence.enumeration.Trend;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

import static jakarta.persistence.EnumType.STRING;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "daily_dam_data")
public class DailyDamData {

    @Builder
    public DailyDamData(LocalDate date,
                        Integer level,
                        Integer inflow,
                        Integer outflow,
                        Trend trend) {
        this.date = date;
        this.level = level;
        this.inflow = inflow;
        this.outflow = outflow;
		this.trend = trend;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name="date", nullable = false)
    private LocalDate date;

    @Column(name="level", nullable = false)
    private Integer level;

    @Column(name="inflow")
    private Integer inflow;

    @Column(name="outflow")
    private Integer outflow;

    @Column(name="trend")
    @Enumerated(value = STRING)
    private Trend trend;

    @ManyToOne
    private Dam dam;
}
