package ru.skypro.recommendation.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.skypro.recommendation.dto.RecommendationDto;
import ru.skypro.recommendation.dto.RecommendationResponse;
import ru.skypro.recommendation.rule.RecommendationRuleSet;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

    private RecommendationService recommendationService;

    @BeforeEach
    void setUp() {
        recommendationService = new RecommendationService(List.of(firstRule, secondRule, thirdRule));
    }

    @Test
    void collectsOnlyPresentRecommendations() {
        UUID userId = UUID.randomUUID();
        RecommendationDto first = new RecommendationDto("Invest 500", UUID.randomUUID(), "Первый продукт");
        RecommendationDto second = new RecommendationDto("Top Saving", UUID.randomUUID(), "Второй продукт");

        when(firstRule.check(userId)).thenReturn(Optional.of(first));
        when(secondRule.check(userId)).thenReturn(Optional.empty());
        when(thirdRule.check(userId)).thenReturn(Optional.of(second));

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

        RecommendationResponse response = recommendationService.getRecommendations(userId);

        assertEquals(userId, response.userId());
        assertTrue(response.recommendations().isEmpty());
    }
}
