package ru.skypro.recommendation.rule;

import org.springframework.stereotype.Component;
import ru.skypro.recommendation.dto.RecommendationDto;
import ru.skypro.recommendation.model.ProductType;
import ru.skypro.recommendation.model.TransactionType;
import ru.skypro.recommendation.repository.RecommendationRepository;

import java.util.Optional;
import java.util.UUID;

@Component
public class Invest500RuleSet implements RecommendationRuleSet {

    private static final long MIN_SAVING_DEPOSIT = 1_000;
    private static final UUID PRODUCT_ID = UUID.fromString("147f6a0f-3b91-413b-ab99-87f081d60d5a");
    private static final String NAME = "Invest 500";
    private static final String TEXT = """
            Откройте свой путь к успеху с индивидуальным инвестиционным счетом (ИИС) от нашего банка! Воспользуйтесь налоговыми льготами и начните инвестировать с умом. Пополните счет до конца года и получите выгоду в виде вычета на взнос в следующем налоговом периоде. Не упустите возможность разнообразить свой портфель, снизить риски и следить за актуальными рыночными тенденциями. Откройте ИИС сегодня и станьте ближе к финансовой независимости!
            """.strip();

    private final RecommendationRepository recommendationRepository;

    public Invest500RuleSet(RecommendationRepository recommendationRepository) {
        this.recommendationRepository = recommendationRepository;
    }

    @Override
    public Optional<RecommendationDto> check(UUID userId) {
        boolean hasDebit = recommendationRepository.hasProductOfType(userId, ProductType.DEBIT);
        if (!hasDebit) {
            return Optional.empty();
        }

        boolean hasInvest = recommendationRepository.hasProductOfType(userId, ProductType.INVEST);
        if (hasInvest) {
            return Optional.empty();
        }

        long savingDeposits = recommendationRepository.getTransactionSum(
                userId, ProductType.SAVING, TransactionType.DEPOSIT);
        if (savingDeposits <= MIN_SAVING_DEPOSIT) {
            return Optional.empty();
        }

        return Optional.of(new RecommendationDto(NAME, PRODUCT_ID, TEXT));
    }
}
