package ru.skypro.recommendation.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.skypro.recommendation.model.ProductType;
import ru.skypro.recommendation.model.TransactionType;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationRepositoryTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    private RecommendationRepository recommendationRepository;

    @BeforeEach
    void setUp() {
        recommendationRepository = new RecommendationRepository(jdbcTemplate);
    }

    @Test
    void cachesUserProductExistenceAndUsesExistsQuery() {
        UUID userId = UUID.randomUUID();
        when(jdbcTemplate.queryForObject(anyString(), eq(Boolean.class), eq(userId), eq("DEBIT")))
                .thenReturn(true);

        assertTrue(recommendationRepository.hasProductOfType(userId, ProductType.DEBIT));
        assertTrue(recommendationRepository.hasProductOfType(userId, ProductType.DEBIT));

        ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate, times(1)).queryForObject(
                sqlCaptor.capture(), eq(Boolean.class), eq(userId), eq("DEBIT"));
        assertTrue(sqlCaptor.getValue().contains("EXISTS"));
    }

    @Test
    void separatesCacheEntriesByUserAndProductType() {
        UUID firstUser = UUID.randomUUID();
        UUID secondUser = UUID.randomUUID();
        when(jdbcTemplate.queryForObject(anyString(), eq(Boolean.class), eq(firstUser), eq("DEBIT")))
                .thenReturn(true);
        when(jdbcTemplate.queryForObject(anyString(), eq(Boolean.class), eq(secondUser), eq("DEBIT")))
                .thenReturn(false);
        when(jdbcTemplate.queryForObject(anyString(), eq(Boolean.class), eq(firstUser), eq("CREDIT")))
                .thenReturn(false);

        assertTrue(recommendationRepository.hasProductOfType(firstUser, ProductType.DEBIT));
        assertFalse(recommendationRepository.hasProductOfType(secondUser, ProductType.DEBIT));
        assertFalse(recommendationRepository.hasProductOfType(firstUser, ProductType.CREDIT));

        verify(jdbcTemplate, times(3)).queryForObject(
                anyString(), eq(Boolean.class), any(UUID.class), anyString());
    }

    @Test
    void usesSeparateCachesForExistenceAndCountQueries() {
        UUID userId = UUID.randomUUID();
        when(jdbcTemplate.queryForObject(anyString(), eq(Boolean.class), eq(userId), eq("DEBIT")))
                .thenReturn(true);
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class), eq(userId), eq("DEBIT")))
                .thenReturn(7L);

        assertTrue(recommendationRepository.hasProductOfType(userId, ProductType.DEBIT));
        assertEquals(7L, recommendationRepository.countTransactionsByProductType(userId, ProductType.DEBIT));
        assertTrue(recommendationRepository.hasProductOfType(userId, ProductType.DEBIT));
        assertEquals(7L, recommendationRepository.countTransactionsByProductType(userId, ProductType.DEBIT));

        verify(jdbcTemplate, times(1)).queryForObject(
                anyString(), eq(Boolean.class), eq(userId), eq("DEBIT"));
        verify(jdbcTemplate, times(1)).queryForObject(
                anyString(), eq(Long.class), eq(userId), eq("DEBIT"));
    }

    @Test
    void cachesTransactionSumByTransactionType() {
        UUID userId = UUID.randomUUID();
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class), eq(userId), eq("DEBIT"), eq("DEPOSIT")))
                .thenReturn(100L);
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class), eq(userId), eq("DEBIT"), eq("WITHDRAW")))
                .thenReturn(40L);

        assertEquals(100L, recommendationRepository.getTransactionSum(
                userId, ProductType.DEBIT, TransactionType.DEPOSIT));
        assertEquals(40L, recommendationRepository.getTransactionSum(
                userId, ProductType.DEBIT, TransactionType.WITHDRAW));
        assertEquals(100L, recommendationRepository.getTransactionSum(
                userId, ProductType.DEBIT, TransactionType.DEPOSIT));

        verify(jdbcTemplate, times(1)).queryForObject(
                anyString(), eq(Long.class), eq(userId), eq("DEBIT"), eq("DEPOSIT"));
        verify(jdbcTemplate, times(1)).queryForObject(
                anyString(), eq(Long.class), eq(userId), eq("DEBIT"), eq("WITHDRAW"));
    }

    @Test
    void clearCachesForcesSubsequentDatabaseQueries() {
        UUID userId = UUID.randomUUID();
        when(jdbcTemplate.queryForObject(anyString(), eq(Boolean.class), eq(userId), eq("DEBIT")))
                .thenReturn(true);
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class), eq(userId), eq("DEBIT")))
                .thenReturn(7L);
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class), eq(userId), eq("DEBIT"), eq("DEPOSIT")))
                .thenReturn(100L);

        assertTrue(recommendationRepository.hasProductOfType(userId, ProductType.DEBIT));
        assertEquals(7L, recommendationRepository.countTransactionsByProductType(userId, ProductType.DEBIT));
        assertEquals(100L, recommendationRepository.getTransactionSum(
                userId, ProductType.DEBIT, TransactionType.DEPOSIT));

        recommendationRepository.clearCaches();

        assertTrue(recommendationRepository.hasProductOfType(userId, ProductType.DEBIT));
        assertEquals(7L, recommendationRepository.countTransactionsByProductType(userId, ProductType.DEBIT));
        assertEquals(100L, recommendationRepository.getTransactionSum(
                userId, ProductType.DEBIT, TransactionType.DEPOSIT));

        verify(jdbcTemplate, times(2)).queryForObject(
                anyString(), eq(Boolean.class), eq(userId), eq("DEBIT"));
        verify(jdbcTemplate, times(2)).queryForObject(
                anyString(), eq(Long.class), eq(userId), eq("DEBIT"));
        verify(jdbcTemplate, times(2)).queryForObject(
                anyString(), eq(Long.class), eq(userId), eq("DEBIT"), eq("DEPOSIT"));
    }
}
