package ru.skypro.recommendation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "rule_stats")
public class RuleStatEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_id", nullable = false, unique = true)
    private RuleEntity rule;

    @Column(name = "trigger_count", nullable = false)
    private long count;

    protected RuleStatEntity() {
    }

    public RuleStatEntity(RuleEntity rule) {
        this.rule = rule;
    }

    public Long getId() {
        return id;
    }

    public RuleEntity getRule() {
        return rule;
    }

    public long getCount() {
        return count;
    }
}
