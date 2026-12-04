package com.gtog.study;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A preflop range chart for a hero position and situation (for example RFI). */
@Entity
@Table(name = "ranges")
public class Range {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "hero_position_id", nullable = false)
    private Long heroPositionId;

    @Column(name = "villain_position_id")
    private Long villainPositionId;

    @Column(name = "situation_type", nullable = false)
    private String situationType;

    private String description;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    protected Range() {}

    public Range(
            Long heroPositionId, Long villainPositionId, String situationType, String description, Integer sortOrder) {
        this.heroPositionId = heroPositionId;
        this.villainPositionId = villainPositionId;
        this.situationType = situationType;
        this.description = description;
        this.sortOrder = sortOrder;
    }

    public Long getId() {
        return id;
    }

    public Long getHeroPositionId() {
        return heroPositionId;
    }

    public Long getVillainPositionId() {
        return villainPositionId;
    }

    public String getSituationType() {
        return situationType;
    }

    public String getDescription() {
        return description;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }
}
