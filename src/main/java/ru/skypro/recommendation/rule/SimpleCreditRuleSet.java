package ru.skypro.recommendation.rule;

import org.springframework.stereotype.Component;
import ru.skypro.recommendation.dto.RecommendationDto;
import ru.skypro.recommendation.model.ProductType;
import ru.skypro.recommendation.model.TransactionType;
import ru.skypro.recommendation.repository.RecommendationRepository;

import java.util.Optional;
import java.util.UUID;

@Component
public class SimpleCreditRuleSet implements RecommendationRuleSet {

    private static final long MIN_DEBIT_WITHDRAWAL = 100_000;
    private static final UUID PRODUCT_ID = UUID.fromString("ab138afb-f3ba-4a93-b74f-0fcee86d447f");
    private static final String NAME = "Простой кредит";
    private static final String TEXT = """
            Откройте мир выгодных кредитов с нами!

            Ищете способ быстро и без лишних хлопот получить нужную сумму? Тогда наш выгодный кредит — именно то, что вам нужно! Мы предлагаем низкие процентные ставки, гибкие условия и индивидуальный подход к каждому клиенту.

            Почему выбирают нас:

            Быстрое рассмотрение заявки. Мы ценим ваше время, поэтому процесс рассмотрения заявки занимает всего несколько часов.

            Удобное оформление. Подать заявку на кредит можно онлайн на нашем сайте или в мобильном приложении.

            Широкий выбор кредитных продуктов. Мы предлагаем кредиты на различные цели: покупку недвижимости, автомобиля, образование, лечение и многое другое.

            Не упустите возможность воспользоваться выгодными условиями кредитования от нашей компании!
            """.strip();

    private final RecommendationRepository recommendationRepository;

    public SimpleCreditRuleSet(RecommendationRepository recommendationRepository) {
        this.recommendationRepository = recommendationRepository;
    }

    @Override
    public Optional<RecommendationDto> check(UUID userId) {
        boolean hasCredit = recommendationRepository.hasProductOfType(userId, ProductType.CREDIT);
        if (hasCredit) {
            return Optional.empty();
        }

        long debitDeposits = recommendationRepository.getTransactionSum(
                userId, ProductType.DEBIT, TransactionType.DEPOSIT);
        long debitWithdrawals = recommendationRepository.getTransactionSum(
                userId, ProductType.DEBIT, TransactionType.WITHDRAW);

        if (debitDeposits > debitWithdrawals && debitWithdrawals > MIN_DEBIT_WITHDRAWAL) {
            return Optional.of(new RecommendationDto(NAME, PRODUCT_ID, TEXT));
        }

        return Optional.empty();
    }
}
