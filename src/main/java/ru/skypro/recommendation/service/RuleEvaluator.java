package ru.skypro.recommendation.service;

import org.springframework.stereotype.Component;
import ru.skypro.recommendation.entity.RuleEntity;
import ru.skypro.recommendation.entity.RuleQueryEntity;
import ru.skypro.recommendation.model.ComparisonOperator;
import ru.skypro.recommendation.model.ProductType;
import ru.skypro.recommendation.model.TransactionType;
import ru.skypro.recommendation.repository.RecommendationRepository;

import java.util.List;
import java.util.UUID;

@Component
public class RuleEvaluator {

    static final long MIN_ACTIVE_TRANSACTIONS = 5;

    private final RecommendationRepository recommendationRepository;

    public RuleEvaluator(RecommendationRepository recommendationRepository) {
        this.recommendationRepository = recommendationRepository;
    }

    public boolean matches(RuleEntity rule, UUID userId) {
        return rule.getQueries().stream()
                .allMatch(query -> evaluate(query, userId));
    }

    private boolean evaluate(RuleQueryEntity query, UUID userId) {
        List<String> arguments = query.getArguments();
        boolean result = switch (query.getQueryType()) {
            case USER_OF -> recommendationRepository.hasProductOfType(
                    userId, productType(arguments, 0));
            case ACTIVE_USER_OF -> recommendationRepository.countTransactionsByProductType(
                    userId, productType(arguments, 0)) >= MIN_ACTIVE_TRANSACTIONS;
            case TRANSACTION_SUM_COMPARE -> compareSumWithConstant(arguments, userId);
            case TRANSACTION_SUM_COMPARE_DEPOSIT_WITHDRAW -> compareDepositWithWithdraw(arguments, userId);
        };
        return query.isNegate() ? !result : result;
    }

    private boolean compareSumWithConstant(List<String> arguments, UUID userId) {
        ProductType productType = productType(arguments, 0);
        TransactionType transactionType = TransactionType.valueOf(argument(arguments, 1));
        ComparisonOperator operator = ComparisonOperator.fromSymbol(argument(arguments, 2));
        long constant = Long.parseLong(argument(arguments, 3));

        long sum = recommendationRepository.getTransactionSum(userId, productType, transactionType);
        return operator.compare(sum, constant);
    }

    private boolean compareDepositWithWithdraw(List<String> arguments, UUID userId) {
        ProductType productType = productType(arguments, 0);
        ComparisonOperator operator = ComparisonOperator.fromSymbol(argument(arguments, 1));

        long deposits = recommendationRepository.getTransactionSum(
                userId, productType, TransactionType.DEPOSIT);
        long withdrawals = recommendationRepository.getTransactionSum(
                userId, productType, TransactionType.WITHDRAW);
        return operator.compare(deposits, withdrawals);
    }

    private static ProductType productType(List<String> arguments, int index) {
        return ProductType.valueOf(argument(arguments, index));
    }

    private static String argument(List<String> arguments, int index) {
        if (arguments == null || index >= arguments.size()) {
            throw new IllegalArgumentException("Missing query argument at index " + index);
        }
        return arguments.get(index);
    }
}
