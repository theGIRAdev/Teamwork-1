package ru.skypro.recommendation.repository;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.skypro.recommendation.model.ProductType;
import ru.skypro.recommendation.model.TransactionType;

import java.time.Duration;
import java.util.UUID;

@Repository
public class RecommendationRepository {

    private static final String EXISTS_SQL = """
            SELECT EXISTS (
                SELECT 1
                FROM transactions t
                JOIN products p ON p.id = t.product_id
                WHERE t.user_id = ? AND p.type = ?
            )
            """;
    private static final String COUNT_SQL = """
            SELECT COUNT(*)
            FROM transactions t
            JOIN products p ON p.id = t.product_id
            WHERE t.user_id = ? AND p.type = ?
            """;
    private static final String SUM_SQL = """
            SELECT COALESCE(SUM(t.amount), 0)
            FROM transactions t
            JOIN products p ON p.id = t.product_id
            WHERE t.user_id = ? AND p.type = ? AND t.type = ?
            """;

    private final JdbcTemplate jdbcTemplate;
    private final Cache<UserProductKey, Boolean> userProductCache = newCache();
    private final Cache<UserProductKey, Long> transactionCountCache = newCache();
    private final Cache<UserProductTransactionKey, Long> transactionSumCache = newCache();

    public RecommendationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean hasProductOfType(UUID userId, ProductType productType) {
        UserProductKey key = new UserProductKey(userId, productType);
        return userProductCache.get(key, k -> {
            Boolean exists = jdbcTemplate.queryForObject(
                    EXISTS_SQL, Boolean.class, k.userId(), k.productType().name());
            return Boolean.TRUE.equals(exists);
        });
    }

    public long countTransactionsByProductType(UUID userId, ProductType productType) {
        UserProductKey key = new UserProductKey(userId, productType);
        return transactionCountCache.get(key, k -> {
            Long count = jdbcTemplate.queryForObject(
                    COUNT_SQL, Long.class, k.userId(), k.productType().name());
            return count == null ? 0L : count;
        });
    }

    public long getTransactionSum(UUID userId, ProductType productType, TransactionType transactionType) {
        UserProductTransactionKey key = new UserProductTransactionKey(userId, productType, transactionType);
        return transactionSumCache.get(key, k -> {
            Long sum = jdbcTemplate.queryForObject(
                    SUM_SQL, Long.class, k.userId(), k.productType().name(), k.transactionType().name());
            return sum == null ? 0L : sum;
        });
    }

    public void clearCaches() {
        userProductCache.invalidateAll();
        transactionCountCache.invalidateAll();
        transactionSumCache.invalidateAll();
    }

    private static <K, V> Cache<K, V> newCache() {
        return Caffeine.newBuilder()
                .maximumSize(100_000)
                .expireAfterAccess(Duration.ofHours(1))
                .build();
    }

    private record UserProductKey(UUID userId, ProductType productType) {
    }

    private record UserProductTransactionKey(
            UUID userId,
            ProductType productType,
            TransactionType transactionType
    ) {
    }
}
