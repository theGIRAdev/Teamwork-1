package ru.skypro.recommendation.rule;

import ru.skypro.recommendation.dto.RecommendationDto;

import java.util.Optional;
import java.util.UUID;

public interface RecommendationRuleSet {

    Optional<RecommendationDto> check(UUID userId);
}
