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
@Table(name = "daily_dam_status")
public class DailyDamStatus {

    @Builder
    public DailyDamStatus(LocalDate date, Integer level, Integer inflow, Integer outflow) {
        this.date = date;
        this.level = level;
        this.inflow = inflow;
        this.outflow = outflow;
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

    @ManyToOne
    private Dam dam;
}
