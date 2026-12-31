package ru.skypro.recommendation.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skypro.recommendation.dto.RecommendationDto;
import ru.skypro.recommendation.dto.RecommendationResponse;
import ru.skypro.recommendation.entity.RuleEntity;
import ru.skypro.recommendation.repository.RuleRepository;
import ru.skypro.recommendation.repository.RuleStatRepository;
import ru.skypro.recommendation.rule.RecommendationRuleSet;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class RecommendationService {

    private final List<RecommendationRuleSet> ruleSets;
    private final RuleRepository ruleRepository;
    private final RuleEvaluator ruleEvaluator;
    private final RuleStatRepository ruleStatRepository;

    public RecommendationService(
            List<RecommendationRuleSet> ruleSets,
            RuleRepository ruleRepository,
            RuleEvaluator ruleEvaluator,
            RuleStatRepository ruleStatRepository) {
        this.ruleSets = ruleSets;
        this.ruleRepository = ruleRepository;
        this.ruleEvaluator = ruleEvaluator;
        this.ruleStatRepository = ruleStatRepository;
    }

    @Transactional(transactionManager = "rulesTransactionManager")
    public RecommendationResponse getRecommendations(UUID userId) {
        List<RecommendationDto> recommendations = new ArrayList<>(ruleSets.stream()
                .map(ruleSet -> ruleSet.check(userId))
                .flatMap(Optional::stream)
                .toList());

        for (RuleEntity rule : ruleRepository.findAll()) {
            if (ruleEvaluator.matches(rule, userId)) {
                recommendations.add(new RecommendationDto(
                        rule.getProductName(),
                        rule.getProductId(),
                        rule.getProductText()));
                ruleStatRepository.increment(rule.getId());
            }
        }

        return new RecommendationResponse(userId, recommendations);
    }
}
