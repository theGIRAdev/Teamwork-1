package ru.skypro.recommendation.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record RuleStatDto(
        @JsonProperty("rule_id") String ruleId,
        @JsonProperty("count") String count
) {
}
