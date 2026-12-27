package com.personal.bluegauge.persistence.entities;

import com.personal.bluegauge.persistence.enumeration.Trend;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "daily_dam_data")
public class DailyDamData {

    public DailyDamData(LocalDate date,
                        Integer level,
                        Integer inflow,
                        Integer outflow,
                        Trend trend) {
        this(date, level, inflow, outflow, trend, null);
    }

    @Builder
    private DailyDamData(LocalDate date,
                         Integer level,
                         Integer inflow,
                         Integer outflow,
                         Trend trend,
                         Dam dam) {
        this.date = date;
        this.level = level;
        this.inflow = inflow;
        this.outflow = outflow;
        this.trend = trend;
        this.dam = dam;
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
    @Enumerated(EnumType.STRING)
    private Trend trend;

    @ManyToOne(optional = false)
    @JoinColumn(name = "dam_code", nullable = false)
    private Dam dam;

    void setDam(Dam dam) {
        this.dam = dam;
    }
}
