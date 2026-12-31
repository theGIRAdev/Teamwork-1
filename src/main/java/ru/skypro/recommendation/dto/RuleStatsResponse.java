package ru.skypro.recommendation.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record RuleStatsResponse(@JsonProperty("stats") List<RuleStatDto> stats) {
}
