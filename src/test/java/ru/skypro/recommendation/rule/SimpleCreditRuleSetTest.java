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
class SimpleCreditRuleSetTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private RecommendationRepository recommendationRepository;

    @InjectMocks
    private SimpleCreditRuleSet simpleCreditRuleSet;

    @Test
    void returnsRecommendationWhenAllConditionsAreMet() {
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.CREDIT)).thenReturn(false);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.DEPOSIT)).thenReturn(150_000L);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.WITHDRAW)).thenReturn(100_001L);

        Optional<RecommendationDto> result = simpleCreditRuleSet.check(USER_ID);

        assertTrue(result.isPresent());
        assertEquals("Простой кредит", result.get().name());
        assertEquals(UUID.fromString("ab138afb-f3ba-4a93-b74f-0fcee86d447f"), result.get().id());
        assertFalse(result.get().text().isBlank());
    }

    @Test
    void returnsEmptyWhenUserHasCreditProduct() {
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.CREDIT)).thenReturn(true);

        assertTrue(simpleCreditRuleSet.check(USER_ID).isEmpty());
        verify(recommendationRepository).hasProductOfType(USER_ID, ProductType.CREDIT);
        verifyNoMoreInteractions(recommendationRepository);
    }

    @Test
    void returnsEmptyWhenDebitWithdrawalsDoNotExceedThreshold() {
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.CREDIT)).thenReturn(false);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.DEPOSIT)).thenReturn(150_000L);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.WITHDRAW)).thenReturn(100_000L);

        assertTrue(simpleCreditRuleSet.check(USER_ID).isEmpty());
    }

    @Test
    void returnsEmptyWhenDebitDepositsDoNotExceedWithdrawals() {
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.CREDIT)).thenReturn(false);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.DEPOSIT)).thenReturn(100_001L);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.WITHDRAW)).thenReturn(100_001L);

        assertTrue(simpleCreditRuleSet.check(USER_ID).isEmpty());
    }
}
