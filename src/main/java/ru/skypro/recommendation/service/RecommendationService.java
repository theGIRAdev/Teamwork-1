package ru.skypro.recommendation.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skypro.recommendation.dto.RecommendationDto;
import ru.skypro.recommendation.dto.RecommendationResponse;
import ru.skypro.recommendation.repository.RuleRepository;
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

    public RecommendationService(
            List<RecommendationRuleSet> ruleSets,
            RuleRepository ruleRepository,
            RuleEvaluator ruleEvaluator) {
        this.ruleSets = ruleSets;
        this.ruleRepository = ruleRepository;
        this.ruleEvaluator = ruleEvaluator;
    }

    @Transactional(transactionManager = "rulesTransactionManager", readOnly = true)
    public RecommendationResponse getRecommendations(UUID userId) {
        List<RecommendationDto> recommendations = new ArrayList<>(ruleSets.stream()
                .map(ruleSet -> ruleSet.check(userId))
                .flatMap(Optional::stream)
                .toList());

        ruleRepository.findAll().stream()
                .filter(rule -> ruleEvaluator.matches(rule, userId))
                .map(rule -> new RecommendationDto(
                        rule.getProductName(),
                        rule.getProductId(),
                        rule.getProductText()))
                .forEach(recommendations::add);

        return new RecommendationResponse(userId, recommendations);
    }
}
