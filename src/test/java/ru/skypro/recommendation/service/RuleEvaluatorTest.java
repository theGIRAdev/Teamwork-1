package ru.skypro.recommendation.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.skypro.recommendation.entity.RuleEntity;
import ru.skypro.recommendation.entity.RuleQueryEntity;
import ru.skypro.recommendation.model.ProductType;
import ru.skypro.recommendation.model.QueryType;
import ru.skypro.recommendation.model.TransactionType;
import ru.skypro.recommendation.repository.RecommendationRepository;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RuleEvaluatorTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private RecommendationRepository recommendationRepository;

    private RuleEvaluator ruleEvaluator;

    @BeforeEach
    void setUp() {
        ruleEvaluator = new RuleEvaluator(recommendationRepository);
    }

    @Test
    void evaluatesUserOfQuery() {
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.DEBIT)).thenReturn(true);

        assertTrue(ruleEvaluator.matches(rule(query(QueryType.USER_OF, false, "DEBIT")), USER_ID));
        verify(recommendationRepository).hasProductOfType(USER_ID, ProductType.DEBIT);
    }

    @Test
    void appliesNegateToUserOfQuery() {
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.CREDIT)).thenReturn(false);

        assertTrue(ruleEvaluator.matches(rule(query(QueryType.USER_OF, true, "CREDIT")), USER_ID));
    }

    @Test
    void evaluatesActiveUserOfQueryAtBoundary() {
        when(recommendationRepository.countTransactionsByProductType(USER_ID, ProductType.DEBIT))
                .thenReturn(5L);

        assertTrue(ruleEvaluator.matches(rule(query(QueryType.ACTIVE_USER_OF, false, "DEBIT")), USER_ID));
    }

    @Test
    void treatsUserWithLessThanFiveTransactionsAsInactive() {
        when(recommendationRepository.countTransactionsByProductType(USER_ID, ProductType.DEBIT))
                .thenReturn(4L);

        assertFalse(ruleEvaluator.matches(rule(query(QueryType.ACTIVE_USER_OF, false, "DEBIT")), USER_ID));
    }

    @Test
    void appliesNegateToActiveUserOfQuery() {
        when(recommendationRepository.countTransactionsByProductType(USER_ID, ProductType.DEBIT))
                .thenReturn(4L);

        assertTrue(ruleEvaluator.matches(rule(query(QueryType.ACTIVE_USER_OF, true, "DEBIT")), USER_ID));
    }

    @ParameterizedTest
    @CsvSource({
            ">,100,101,true",
            ">,100,100,false",
            ">=,100,100,true",
            "<,100,99,true",
            "<=,100,100,true",
            "=,100,100,true",
            "=,100,101,false"
    })
    void comparesTransactionSumWithConstant(
            String operator,
            int constant,
            long sum,
            boolean expected) {
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.DEPOSIT))
                .thenReturn(sum);
        RuleQueryEntity query = query(
                QueryType.TRANSACTION_SUM_COMPARE,
                false,
                "DEBIT",
                "DEPOSIT",
                operator,
                String.valueOf(constant)
        );

        assertEquals(expected, ruleEvaluator.matches(rule(query), USER_ID));
    }

    @Test
    void appliesNegateToTransactionSumComparison() {
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.DEPOSIT))
                .thenReturn(100L);
        RuleQueryEntity query = query(
                QueryType.TRANSACTION_SUM_COMPARE,
                true,
                "DEBIT",
                "DEPOSIT",
                ">",
                "100"
        );

        assertTrue(ruleEvaluator.matches(rule(query), USER_ID));
    }

    @Test
    void comparesDepositSumWithWithdrawSum() {
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.DEPOSIT))
                .thenReturn(120L);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.WITHDRAW))
                .thenReturn(80L);

        assertTrue(ruleEvaluator.matches(
                rule(query(QueryType.TRANSACTION_SUM_COMPARE_DEPOSIT_WITHDRAW, false, "DEBIT", ">")),
                USER_ID
        ));
    }

    @Test
    void appliesNegateToDepositWithdrawComparison() {
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.DEPOSIT))
                .thenReturn(80L);
        when(recommendationRepository.getTransactionSum(USER_ID, ProductType.DEBIT, TransactionType.WITHDRAW))
                .thenReturn(80L);

        assertTrue(ruleEvaluator.matches(
                rule(query(QueryType.TRANSACTION_SUM_COMPARE_DEPOSIT_WITHDRAW, true, "DEBIT", ">")),
                USER_ID
        ));
    }

    @Test
    void requiresAllQueriesInRuleToBeTrue() {
        when(recommendationRepository.hasProductOfType(USER_ID, ProductType.DEBIT)).thenReturn(true);
        when(recommendationRepository.countTransactionsByProductType(USER_ID, ProductType.CREDIT))
                .thenReturn(1L);

        RuleEntity rule = rule(
                query(QueryType.USER_OF, false, "DEBIT"),
                query(QueryType.ACTIVE_USER_OF, false, "CREDIT")
        );

        assertFalse(ruleEvaluator.matches(rule, USER_ID));
    }

    private static RuleEntity rule(RuleQueryEntity... queries) {
        return new RuleEntity("Продукт", UUID.randomUUID(), "Описание", List.of(queries));
    }

    private static RuleQueryEntity query(QueryType type, boolean negate, String... arguments) {
        return new RuleQueryEntity(type, List.of(arguments), negate);
    }
}
