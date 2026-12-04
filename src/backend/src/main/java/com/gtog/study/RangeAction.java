package com.gtog.study;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Frequency (0-100) of one action for one hand of a range. */
@Entity
@Table(name = "range_actions")
public class RangeAction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "range_id", nullable = false)
    private Long rangeId;

    @Column(name = "hand_id", nullable = false)
    private Integer handId;

    @Column(nullable = false)
    private Action action;

    @Column(nullable = false)
    private Double frequency;

    protected RangeAction() {}

    public RangeAction(Long rangeId, Integer handId, Action action, Double frequency) {
        this.rangeId = rangeId;
        this.handId = handId;
        this.action = action;
        this.frequency = frequency;
    }

    public Long getId() {
        return id;
    }

    public Long getRangeId() {
        return rangeId;
    }

    public Integer getHandId() {
        return handId;
    }

    public Action getAction() {
        return action;
    }

    public Double getFrequency() {
        return frequency;
    }
}
