package ru.skypro.recommendation.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import ru.skypro.recommendation.model.QueryType;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "rule_queries")
public class RuleQueryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "query_type", nullable = false)
    private QueryType queryType;

    @Column(name = "negate", nullable = false)
    private boolean negate;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "rule_query_arguments", joinColumns = @JoinColumn(name = "rule_query_id"))
    @OrderColumn(name = "argument_order")
    @Column(name = "argument", nullable = false)
    private List<String> arguments = new ArrayList<>();

    protected RuleQueryEntity() {
    }

    public RuleQueryEntity(QueryType queryType, List<String> arguments, boolean negate) {
        this.queryType = queryType;
        this.arguments = new ArrayList<>(arguments);
        this.negate = negate;
    }

    public QueryType getQueryType() {
        return queryType;
    }

    public boolean isNegate() {
        return negate;
    }

    public List<String> getArguments() {
        return arguments;
    }
}
