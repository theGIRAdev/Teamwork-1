package ru.skypro.recommendation.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import ru.skypro.recommendation.dto.RecommendationDto;
import ru.skypro.recommendation.dto.RecommendationResponse;
import ru.skypro.recommendation.entity.RuleEntity;
import ru.skypro.recommendation.entity.RuleQueryEntity;
import ru.skypro.recommendation.model.QueryType;
import ru.skypro.recommendation.repository.RuleRepository;
import ru.skypro.recommendation.repository.RuleStatRepository;
import ru.skypro.recommendation.rule.RecommendationRuleSet;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

    @Mock
    private RecommendationRuleSet firstRule;

    @Mock
    private RecommendationRuleSet secondRule;

    @Mock
    private RecommendationRuleSet thirdRule;

    @Mock
    private RuleRepository ruleRepository;

    @Mock
    private RuleEvaluator ruleEvaluator;

    @Mock
    private RuleStatRepository ruleStatRepository;

    private RecommendationService recommendationService;

    @BeforeEach
    void setUp() {
        recommendationService = new RecommendationService(
                List.of(firstRule, secondRule, thirdRule),
                ruleRepository,
                ruleEvaluator,
                ruleStatRepository
        );
    }

    @Test
    void collectsOnlyPresentRecommendations() {
        UUID userId = UUID.randomUUID();
        RecommendationDto first = new RecommendationDto("Invest 500", UUID.randomUUID(), "Первый продукт");
        RecommendationDto second = new RecommendationDto("Top Saving", UUID.randomUUID(), "Второй продукт");

        when(firstRule.check(userId)).thenReturn(Optional.of(first));
        when(secondRule.check(userId)).thenReturn(Optional.empty());
        when(thirdRule.check(userId)).thenReturn(Optional.of(second));
        when(ruleRepository.findAll()).thenReturn(List.of());

        RecommendationResponse response = recommendationService.getRecommendations(userId);

        assertEquals(userId, response.userId());
        assertEquals(List.of(first, second), response.recommendations());
        verify(firstRule).check(userId);
        verify(secondRule).check(userId);
        verify(thirdRule).check(userId);
    }

    @Test
    void returnsEmptyListWhenNoRulesMatch() {
        UUID userId = UUID.randomUUID();

        when(firstRule.check(userId)).thenReturn(Optional.empty());
        when(secondRule.check(userId)).thenReturn(Optional.empty());
        when(thirdRule.check(userId)).thenReturn(Optional.empty());
        when(ruleRepository.findAll()).thenReturn(List.of());

        RecommendationResponse response = recommendationService.getRecommendations(userId);

        assertEquals(userId, response.userId());
        assertTrue(response.recommendations().isEmpty());
    }

    @Test
    void addsRecommendationsFromDynamicRules() {
        UUID userId = UUID.randomUUID();
        RecommendationDto fixed = new RecommendationDto("Invest 500", UUID.randomUUID(), "Фиксированная рекомендация");
        UUID dynamicProductId = UUID.randomUUID();
        RuleEntity dynamicRule = new RuleEntity(
                "Новый продукт",
                dynamicProductId,
                "Описание динамического продукта",
                List.of(new RuleQueryEntity(QueryType.USER_OF, List.of("DEBIT"), false))
        );
        ReflectionTestUtils.setField(dynamicRule, "id", 11L);

        when(firstRule.check(userId)).thenReturn(Optional.of(fixed));
        when(secondRule.check(userId)).thenReturn(Optional.empty());
        when(thirdRule.check(userId)).thenReturn(Optional.empty());
        when(ruleRepository.findAll()).thenReturn(List.of(dynamicRule));
        when(ruleEvaluator.matches(dynamicRule, userId)).thenReturn(true);

        RecommendationResponse response = recommendationService.getRecommendations(userId);

        assertEquals(userId, response.userId());
        assertEquals(List.of(
                fixed,
                new RecommendationDto("Новый продукт", dynamicProductId, "Описание динамического продукта")
        ), response.recommendations());
        verify(ruleRepository).findAll();
        verify(ruleEvaluator).matches(dynamicRule, userId);
        verify(ruleStatRepository).increment(11L);
    }

    @Test
    void doesNotIncrementStatisticsWhenDynamicRuleDoesNotMatch() {
        UUID userId = UUID.randomUUID();
        RuleEntity dynamicRule = new RuleEntity(
                "Новый продукт",
                UUID.randomUUID(),
                "Описание динамического продукта",
                List.of(new RuleQueryEntity(QueryType.USER_OF, List.of("CREDIT"), false))
        );
        ReflectionTestUtils.setField(dynamicRule, "id", 12L);

        when(firstRule.check(userId)).thenReturn(Optional.empty());
        when(secondRule.check(userId)).thenReturn(Optional.empty());
        when(thirdRule.check(userId)).thenReturn(Optional.empty());
        when(ruleRepository.findAll()).thenReturn(List.of(dynamicRule));
        when(ruleEvaluator.matches(dynamicRule, userId)).thenReturn(false);

        RecommendationResponse response = recommendationService.getRecommendations(userId);

        assertTrue(response.recommendations().isEmpty());
        verify(ruleStatRepository, never()).increment(12L);
    }
}
