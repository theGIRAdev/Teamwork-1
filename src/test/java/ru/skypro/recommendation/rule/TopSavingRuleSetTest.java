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
class TopSavingRuleSetTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private RecommendationRepository recommendationRepository;

    @InjectMocks
    private TopSavingRuleSet topSavingRuleSet;

    @Test
    void returnsRecommendationWhenDebitDepositsReachThreshold() {
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.DEBIT)).thenReturn(true);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.DEPOSIT)).thenReturn(50_000L);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.SAVING, TransactionType.DEPOSIT)).thenReturn(0L);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.WITHDRAW)).thenReturn(49_999L);

        Optional<RecommendationDto> result = topSavingRuleSet.check(USER_ID);

        assertTrue(result.isPresent());
        assertEquals("Top Saving", result.get().name());
        assertEquals(UUID.fromString("59efc529-2fff-41af-baff-90ccd7402925"), result.get().id());
        assertFalse(result.get().text().isBlank());
    }

    @Test
    void returnsRecommendationWhenSavingDepositsReachThreshold() {
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.DEBIT)).thenReturn(true);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.DEPOSIT)).thenReturn(10_000L);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.SAVING, TransactionType.DEPOSIT)).thenReturn(50_000L);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.WITHDRAW)).thenReturn(9_999L);

        assertTrue(topSavingRuleSet.check(USER_ID).isPresent());
    }

    @Test
    void returnsEmptyWhenUserHasNoDebitProduct() {
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.DEBIT)).thenReturn(false);

        assertTrue(topSavingRuleSet.check(USER_ID).isEmpty());
        verify(recommendationRepository).hasProductOfType(USER_ID, ProductType.DEBIT);
        verifyNoMoreInteractions(recommendationRepository);
    }

    @Test
    void returnsEmptyWhenBothDepositSumsAreBelowThreshold() {
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.DEBIT)).thenReturn(true);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.DEPOSIT)).thenReturn(49_999L);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.SAVING, TransactionType.DEPOSIT)).thenReturn(49_999L);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.WITHDRAW)).thenReturn(10_000L);

        assertTrue(topSavingRuleSet.check(USER_ID).isEmpty());
    }

    @Test
    void returnsEmptyWhenDebitWithdrawalsEqualDeposits() {
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.DEBIT)).thenReturn(true);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.DEPOSIT)).thenReturn(50_000L);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.SAVING, TransactionType.DEPOSIT)).thenReturn(10_000L);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.WITHDRAW)).thenReturn(50_000L);

        assertTrue(topSavingRuleSet.check(USER_ID).isEmpty());
    }
}
