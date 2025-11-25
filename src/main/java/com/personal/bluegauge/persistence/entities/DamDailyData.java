package com.personal.bluegauge.persistence.entities;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "dam_daily_data")
public class DamDailyData {

    @Builder
    public DamDailyData(LocalDate date, Integer volume, Integer inflow, Integer outflow) {
        this.date = date;
        this.volume = volume;
        this.inflow = inflow;
        this.outflow = outflow;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name="date", nullable = false)
    private LocalDate date;

    @Column(name="volume", nullable = false)
    private Integer volume;

    @Column(name="inflow")
    private Integer inflow;

    @Column(name="outflow")
    private Integer outflow;

}
