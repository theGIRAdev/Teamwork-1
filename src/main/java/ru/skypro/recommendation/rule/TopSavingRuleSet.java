package ru.skypro.recommendation.rule;

import org.springframework.stereotype.Component;
import ru.skypro.recommendation.dto.RecommendationDto;
import ru.skypro.recommendation.model.ProductType;
import ru.skypro.recommendation.model.TransactionType;
import ru.skypro.recommendation.repository.RecommendationRepository;

import java.util.Optional;
import java.util.UUID;

@Component
public class TopSavingRuleSet implements RecommendationRuleSet {

    private static final long MIN_CATEGORY_DEPOSIT = 50_000;
    private static final UUID PRODUCT_ID = UUID.fromString("59efc529-2fff-41af-baff-90ccd7402925");
    private static final String NAME = "Top Saving";
    private static final String TEXT = """
            Откройте свою собственную «Копилку» с нашим банком! «Копилка» — это уникальный банковский инструмент, который поможет вам легко и удобно накапливать деньги на важные цели. Больше никаких забытых чеков и потерянных квитанций — всё под контролем!

            Преимущества «Копилки»:

            Накопление средств на конкретные цели. Установите лимит и срок накопления, и банк будет автоматически переводить определенную сумму на ваш счет.

            Прозрачность и контроль. Отслеживайте свои доходы и расходы, контролируйте процесс накопления и корректируйте стратегию при необходимости.

            Безопасность и надежность. Ваши средства находятся под защитой банка, а доступ к ним возможен только через мобильное приложение или интернет-банкинг.

            Начните использовать «Копилку» уже сегодня и станьте ближе к своим финансовым целям!
            """.strip();

    private final RecommendationRepository recommendationRepository;

    public TopSavingRuleSet(RecommendationRepository recommendationRepository) {
        this.recommendationRepository = recommendationRepository;
    }

    @Override
    public Optional<RecommendationDto> check(UUID userId) {
        boolean hasDebit = recommendationRepository.hasProductOfType(userId, ProductType.DEBIT);
        if (!hasDebit) {
            return Optional.empty();
        }

        long debitDeposits = recommendationRepository.getTransactionSum(
                userId, ProductType.DEBIT, TransactionType.DEPOSIT);
        long savingDeposits = recommendationRepository.getTransactionSum(
                userId, ProductType.SAVING, TransactionType.DEPOSIT);
        long debitWithdrawals = recommendationRepository.getTransactionSum(
                userId, ProductType.DEBIT, TransactionType.WITHDRAW);

        boolean hasEnoughSavings = debitDeposits >= MIN_CATEGORY_DEPOSIT
                || savingDeposits >= MIN_CATEGORY_DEPOSIT;
        if (hasEnoughSavings && debitDeposits > debitWithdrawals) {
            return Optional.of(new RecommendationDto(NAME, PRODUCT_ID, TEXT));
        }

        return Optional.empty();
    }
}
