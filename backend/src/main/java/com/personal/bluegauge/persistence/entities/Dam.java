package com.personal.bluegauge.persistence.entities;

import com.personal.bluegauge.persistence.enumeration.BasinCode;
import com.personal.bluegauge.persistence.enumeration.DamName;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "dams")
public class Dam {

    @Builder
    public Dam(BasinCode basinCode, DamName name, Integer totalVolume, Integer deadVolume) {
        this.basinCode = basinCode;
        this.name = name;
        this.totalVolume = totalVolume;
        this.deadVolume = deadVolume;
        dailyDamsStatuses = new ArrayList<>();
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "basin_code", nullable = false)
    private BasinCode basinCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "name", nullable = false)
    private DamName name;

    @Column(name = "total_volume", nullable = false)
    private Integer totalVolume;

    @Column(name = "dead_volume", nullable = false)
    private Integer deadVolume;

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "dam_id")
    private List<DailyDamStatus> dailyDamsStatuses;

    public boolean addDailyDamStatus(DailyDamStatus status) {
        return this.dailyDamsStatuses.add(status);
    }
}
