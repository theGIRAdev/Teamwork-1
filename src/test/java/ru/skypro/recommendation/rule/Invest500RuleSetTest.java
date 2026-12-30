package ru.skypro.recommendation.rule;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.skypro.recommendation.dto.RecommendationDto;
import ru.skypro.recommendation.model.ProductType;
import ru.skypro.recommendation.model.TransactionType;
import ru.skypro.recommendation.repository.RecommendationRepository;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class Invest500RuleSetTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private RecommendationRepository recommendationRepository;

    @InjectMocks
    private Invest500RuleSet invest500RuleSet;

    @Test
    void returnsRecommendationWhenAllConditionsAreMet() {
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.DEBIT)).thenReturn(true);
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.INVEST)).thenReturn(false);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.SAVING, TransactionType.DEPOSIT)).thenReturn(1001L);

        Optional<RecommendationDto> result = invest500RuleSet.check(USER_ID);

        assertTrue(result.isPresent());
        assertEquals("Invest 500", result.get().name());
        assertEquals(UUID.fromString("147f6a0f-3b91-413b-ab99-87f081d60d5a"), result.get().id());
        assertFalse(result.get().text().isBlank());
    }

    @Test
    void returnsEmptyWhenUserHasNoDebitProduct() {
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.DEBIT)).thenReturn(false);

        assertTrue(invest500RuleSet.check(USER_ID).isEmpty());
        verify(recommendationRepository).hasProductOfType(USER_ID, ProductType.DEBIT);
        verifyNoMoreInteractions(recommendationRepository);
    }

    @Test
    void returnsEmptyWhenUserAlreadyHasInvestProduct() {
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.DEBIT)).thenReturn(true);
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.INVEST)).thenReturn(true);

        assertTrue(invest500RuleSet.check(USER_ID).isEmpty());
        verify(recommendationRepository).hasProductOfType(USER_ID, ProductType.INVEST);
        verifyNoMoreInteractions(recommendationRepository);
    }

    @Test
    void returnsEmptyWhenSavingDepositsDoNotExceedThreshold() {
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.DEBIT)).thenReturn(true);
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.INVEST)).thenReturn(false);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.SAVING, TransactionType.DEPOSIT)).thenReturn(1000L);

        assertTrue(invest500RuleSet.check(USER_ID).isEmpty());
    }
}
