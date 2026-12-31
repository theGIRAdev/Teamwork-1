package ru.skypro.recommendation.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.skypro.recommendation.dto.RuleListResponse;
import ru.skypro.recommendation.dto.RuleQueryDto;
import ru.skypro.recommendation.dto.RuleRequest;
import ru.skypro.recommendation.dto.RuleResponse;
import ru.skypro.recommendation.dto.RuleStatDto;
import ru.skypro.recommendation.dto.RuleStatsResponse;
import ru.skypro.recommendation.model.QueryType;
import ru.skypro.recommendation.service.RuleService;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RuleController.class)
class RuleControllerTest {

    private static final String RULE_JSON = """
            {
              "product_name": "Инвестиционный продукт",
              "product_id": "147f6a0f-3b91-413b-ab99-87f081d60d5a",
              "product_text": "Описание продукта",
              "rule": [
                {
                  "query": "USER_OF",
                  "arguments": ["CREDIT"],
                  "negate": true
                },
                {
                  "query": "TRANSACTION_SUM_COMPARE",
                  "arguments": ["DEBIT", "DEPOSIT", ">", "100000"],
                  "negate": false
                }
              ]
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RuleService ruleService;

    @Test
    void createsRuleAndReturnsItWithId() throws Exception {
        RuleResponse response = new RuleResponse(
                1L,
                "Инвестиционный продукт",
                UUID.fromString("147f6a0f-3b91-413b-ab99-87f081d60d5a"),
                "Описание продукта",
                List.of(
                        new RuleQueryDto(QueryType.USER_OF, List.of("CREDIT"), true),
                        new RuleQueryDto(
                                QueryType.TRANSACTION_SUM_COMPARE,
                                List.of("DEBIT", "DEPOSIT", ">", "100000"),
                                false
                        )
                )
        );
        when(ruleService.createRule(any(RuleRequest.class))).thenReturn(response);

        mockMvc.perform(post("/rule")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(RULE_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.product_name").value("Инвестиционный продукт"))
                .andExpect(jsonPath("$.product_id").value("147f6a0f-3b91-413b-ab99-87f081d60d5a"))
                .andExpect(jsonPath("$.product_text").value("Описание продукта"))
                .andExpect(jsonPath("$.rule", hasSize(2)))
                .andExpect(jsonPath("$.rule[0].query").value("USER_OF"))
                .andExpect(jsonPath("$.rule[0].arguments[0]").value("CREDIT"))
                .andExpect(jsonPath("$.rule[0].negate").value(true))
                .andExpect(jsonPath("$.rule[1].arguments[2]").value(">"));
    }

    @Test
    void returnsAllRulesInDataField() throws Exception {
        RuleResponse response = new RuleResponse(
                1L,
                "Продукт",
                UUID.randomUUID(),
                "Описание",
                List.of(new RuleQueryDto(QueryType.USER_OF, List.of("DEBIT"), false))
        );
        when(ruleService.getAllRules()).thenReturn(new RuleListResponse(List.of(response)));

        mockMvc.perform(get("/rule"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].id").value(1))
                .andExpect(jsonPath("$.data[0].product_name").value("Продукт"))
                .andExpect(jsonPath("$.data[0].rule[0].query").value("USER_OF"));
    }

    @Test
    void returnsStatisticsForAllRules() throws Exception {
        when(ruleService.getStats()).thenReturn(new RuleStatsResponse(List.of(
                new RuleStatDto("1", "5"),
                new RuleStatDto("2", "0")
        )));

        mockMvc.perform(get("/rule/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stats", hasSize(2)))
                .andExpect(jsonPath("$.stats[0].rule_id").value("1"))
                .andExpect(jsonPath("$.stats[0].count").value("5"))
                .andExpect(jsonPath("$.stats[1].rule_id").value("2"))
                .andExpect(jsonPath("$.stats[1].count").value("0"));
    }

    @Test
    void deletesRuleAndReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/rule/1"))
                .andExpect(status().isNoContent());

        verify(ruleService).deleteRule("1");
    }
}
