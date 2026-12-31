package ru.skypro.recommendation.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import ru.skypro.recommendation.dto.RuleListResponse;
import ru.skypro.recommendation.dto.RuleQueryDto;
import ru.skypro.recommendation.dto.RuleRequest;
import ru.skypro.recommendation.dto.RuleResponse;
import ru.skypro.recommendation.dto.RuleStatsResponse;
import ru.skypro.recommendation.entity.RuleEntity;
import ru.skypro.recommendation.entity.RuleQueryEntity;
import ru.skypro.recommendation.entity.RuleStatEntity;
import ru.skypro.recommendation.model.QueryType;
import ru.skypro.recommendation.repository.RuleRepository;
import ru.skypro.recommendation.repository.RuleStatRepository;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RuleServiceTest {

    @Mock
    private RuleRepository ruleRepository;

    @Mock
    private RuleStatRepository ruleStatRepository;

    @InjectMocks
    private RuleService ruleService;

    @Test
    void createsRuleAndReturnsSavedEntity() {
        UUID productId = UUID.randomUUID();
        RuleRequest request = new RuleRequest(
                "Новый продукт",
                productId,
                "Описание нового продукта",
                List.of(
                        new RuleQueryDto(QueryType.USER_OF, List.of("CREDIT"), true),
                        new RuleQueryDto(
                                QueryType.TRANSACTION_SUM_COMPARE,
                                List.of("DEBIT", "DEPOSIT", ">", "100000"),
                                false
                        )
                )
        );
        when(ruleRepository.save(any(RuleEntity.class))).thenAnswer(invocation -> {
            RuleEntity entity = invocation.getArgument(0);
            ReflectionTestUtils.setField(entity, "id", 7L);
            return entity;
        });

        RuleResponse response = ruleService.createRule(request);

        assertEquals(7L, response.id());
        assertEquals("Новый продукт", response.productName());
        assertEquals(productId, response.productId());
        assertEquals("Описание нового продукта", response.productText());
        assertEquals(2, response.rule().size());
        assertEquals(QueryType.USER_OF, response.rule().get(0).query());
        assertEquals(List.of("CREDIT"), response.rule().get(0).arguments());
        assertEquals(true, response.rule().get(0).negate());

        ArgumentCaptor<RuleEntity> captor = ArgumentCaptor.forClass(RuleEntity.class);
        verify(ruleRepository).save(captor.capture());
        RuleEntity saved = captor.getValue();
        assertEquals(2, saved.getQueries().size());
        RuleQueryEntity firstQuery = saved.getQueries().get(0);
        assertEquals(QueryType.USER_OF, firstQuery.getQueryType());
        assertEquals(List.of("CREDIT"), firstQuery.getArguments());
        assertEquals(true, firstQuery.isNegate());

        ArgumentCaptor<RuleStatEntity> statCaptor = ArgumentCaptor.forClass(RuleStatEntity.class);
        verify(ruleStatRepository).save(statCaptor.capture());
        assertEquals(saved, statCaptor.getValue().getRule());
        assertEquals(0L, statCaptor.getValue().getCount());
    }

    @Test
    void rejectsRuleWithInvalidQueryArguments() {
        RuleRequest request = new RuleRequest(
                "Новый продукт",
                UUID.randomUUID(),
                "Описание",
                List.of(new RuleQueryDto(
                        QueryType.TRANSACTION_SUM_COMPARE,
                        List.of("DEBIT", "DEPOSIT", ">", "-1"),
                        false
                ))
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> ruleService.createRule(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(ruleRepository);
    }

    @Test
    void returnsAllRules() {
        RuleEntity entity = new RuleEntity(
                "Продукт",
                UUID.randomUUID(),
                "Описание",
                List.of(new RuleQueryEntity(QueryType.USER_OF, List.of("DEBIT"), false))
        );
        ReflectionTestUtils.setField(entity, "id", 3L);
        when(ruleRepository.findAll()).thenReturn(List.of(entity));

        RuleListResponse response = ruleService.getAllRules();

        assertEquals(1, response.data().size());
        assertEquals(3L, response.data().get(0).id());
        assertEquals("Продукт", response.data().get(0).productName());
        assertEquals(QueryType.USER_OF, response.data().get(0).rule().get(0).query());
    }

    @Test
    void returnsStatsForAllRulesIncludingZeroCounts() {
        RuleEntity first = new RuleEntity("Первый продукт", UUID.randomUUID(), "Описание", List.of());
        RuleEntity second = new RuleEntity("Второй продукт", UUID.randomUUID(), "Описание", List.of());
        ReflectionTestUtils.setField(first, "id", 1L);
        ReflectionTestUtils.setField(second, "id", 2L);
        RuleStatEntity firstStat = new RuleStatEntity(first);
        ReflectionTestUtils.setField(firstStat, "count", 5L);
        when(ruleRepository.findAll()).thenReturn(List.of(first, second));
        when(ruleStatRepository.findAllWithRule()).thenReturn(List.of(firstStat));

        RuleStatsResponse response = ruleService.getStats();

        assertEquals(2, response.stats().size());
        assertEquals("1", response.stats().get(0).ruleId());
        assertEquals("5", response.stats().get(0).count());
        assertEquals("2", response.stats().get(1).ruleId());
        assertEquals("0", response.stats().get(1).count());
    }

    @Test
    void deletesRuleById() {
        when(ruleRepository.existsById(5L)).thenReturn(true);

        ruleService.deleteRule("5");

        verify(ruleRepository).deleteById(5L);
    }

    @Test
    void deletesRuleByProductId() {
        UUID productId = UUID.randomUUID();
        RuleEntity entity = new RuleEntity("Продукт", productId, "Описание", List.of());
        when(ruleRepository.findByProductId(productId)).thenReturn(List.of(entity));

        ruleService.deleteRule(productId.toString());

        verify(ruleRepository).deleteAll(List.of(entity));
    }

    @Test
    void returnsNotFoundWhenRuleDoesNotExist() {
        when(ruleRepository.existsById(99L)).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> ruleService.deleteRule("99"));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(ruleRepository, never()).deleteById(99L);
    }
}
