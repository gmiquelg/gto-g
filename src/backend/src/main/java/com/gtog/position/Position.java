package com.gtog.position;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A table position. 6-max: LJ, HJ, CO, BTN, SB, BB; 9-max adds UTG, UTG+1 and UTG+2 before them. */
@Entity
@Table(name = "positions")
public class Position {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "table_size", nullable = false)
    private Integer tableSize;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    protected Position() {}

    public Position(String name, Integer tableSize, Integer sortOrder) {
        this.name = name;
        this.tableSize = tableSize;
        this.sortOrder = sortOrder;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Integer getTableSize() {
        return tableSize;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }
}
