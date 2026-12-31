package ru.skypro.recommendation.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.skypro.recommendation.dto.RuleListResponse;
import ru.skypro.recommendation.dto.RuleQueryDto;
import ru.skypro.recommendation.dto.RuleRequest;
import ru.skypro.recommendation.dto.RuleResponse;
import ru.skypro.recommendation.dto.RuleStatDto;
import ru.skypro.recommendation.dto.RuleStatsResponse;
import ru.skypro.recommendation.entity.RuleEntity;
import ru.skypro.recommendation.entity.RuleQueryEntity;
import ru.skypro.recommendation.entity.RuleStatEntity;
import ru.skypro.recommendation.model.ComparisonOperator;
import ru.skypro.recommendation.model.ProductType;
import ru.skypro.recommendation.model.TransactionType;
import ru.skypro.recommendation.repository.RuleRepository;
import ru.skypro.recommendation.repository.RuleStatRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class RuleService {

    private static final String TRANSACTION_MANAGER = "rulesTransactionManager";

    private final RuleRepository ruleRepository;
    private final RuleStatRepository ruleStatRepository;

    public RuleService(RuleRepository ruleRepository, RuleStatRepository ruleStatRepository) {
        this.ruleRepository = ruleRepository;
        this.ruleStatRepository = ruleStatRepository;
    }

    @Transactional(transactionManager = TRANSACTION_MANAGER)
    public RuleResponse createRule(RuleRequest request) {
        validateRequest(request);

        List<RuleQueryEntity> queries = new ArrayList<>();
        for (RuleQueryDto query : request.rule()) {
            queries.add(new RuleQueryEntity(query.query(), query.arguments(), query.negate()));
        }

        RuleEntity entity = new RuleEntity(
                request.productName(),
                request.productId(),
                request.productText(),
                queries
        );
        RuleEntity savedRule = ruleRepository.save(entity);
        ruleStatRepository.save(new RuleStatEntity(savedRule));
        return toResponse(savedRule);
    }

    @Transactional(transactionManager = TRANSACTION_MANAGER, readOnly = true)
    public RuleListResponse getAllRules() {
        List<RuleResponse> rules = ruleRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
        return new RuleListResponse(rules);
    }

    @Transactional(transactionManager = TRANSACTION_MANAGER, readOnly = true)
    public RuleStatsResponse getStats() {
        List<RuleEntity> rules = ruleRepository.findAll();
        Map<Long, Long> counts = ruleStatRepository.findAllWithRule().stream()
                .collect(Collectors.toMap(
                        stat -> stat.getRule().getId(),
                        RuleStatEntity::getCount
                ));
        List<RuleStatDto> stats = rules.stream()
                .map(rule -> new RuleStatDto(
                        String.valueOf(rule.getId()),
                        String.valueOf(counts.getOrDefault(rule.getId(), 0L))
                ))
                .toList();
        return new RuleStatsResponse(stats);
    }

    @Transactional(transactionManager = TRANSACTION_MANAGER)
    public void deleteRule(String id) {
        Long ruleId = parseLongOrNull(id);
        if (ruleId != null) {
            if (ruleRepository.existsById(ruleId)) {
                ruleRepository.deleteById(ruleId);
                return;
            }
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Rule not found");
        }

        UUID productId = parseUuidOrNull(id);
        if (productId != null) {
            List<RuleEntity> rules = ruleRepository.findByProductId(productId);
            if (!rules.isEmpty()) {
                ruleRepository.deleteAll(rules);
                return;
            }
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Rule not found");
    }

    private RuleResponse toResponse(RuleEntity entity) {
        List<RuleQueryDto> queries = entity.getQueries().stream()
                .map(query -> new RuleQueryDto(
                        query.getQueryType(),
                        List.copyOf(query.getArguments()),
                        query.isNegate()))
                .toList();
        return new RuleResponse(
                entity.getId(),
                entity.getProductName(),
                entity.getProductId(),
                entity.getProductText(),
                queries
        );
    }

    private void validateRequest(RuleRequest request) {
        if (request == null) {
            throw badRequest("Rule request must not be null");
        }
        if (request.productName() == null || request.productName().isBlank()) {
            throw badRequest("Product name must not be blank");
        }
        if (request.productId() == null) {
            throw badRequest("Product id must not be null");
        }
        if (request.productText() == null || request.productText().isBlank()) {
            throw badRequest("Product text must not be blank");
        }
        if (request.rule() == null || request.rule().isEmpty()) {
            throw badRequest("Rule must contain at least one query");
        }
        for (RuleQueryDto query : request.rule()) {
            validateQuery(query);
        }
    }

    private void validateQuery(RuleQueryDto query) {
        if (query == null || query.query() == null) {
            throw badRequest("Query type must not be null");
        }
        try {
            switch (query.query()) {
                case USER_OF, ACTIVE_USER_OF -> {
                    requireArgumentCount(query.arguments(), 1);
                    ProductType.valueOf(argument(query.arguments(), 0));
                }
                case TRANSACTION_SUM_COMPARE -> {
                    requireArgumentCount(query.arguments(), 4);
                    ProductType.valueOf(argument(query.arguments(), 0));
                    TransactionType.valueOf(argument(query.arguments(), 1));
                    ComparisonOperator.fromSymbol(argument(query.arguments(), 2));
                    int constant = Integer.parseInt(argument(query.arguments(), 3));
                    if (constant < 0) {
                        throw new IllegalArgumentException("Constant must be non-negative");
                    }
                }
                case TRANSACTION_SUM_COMPARE_DEPOSIT_WITHDRAW -> {
                    requireArgumentCount(query.arguments(), 2);
                    ProductType.valueOf(argument(query.arguments(), 0));
                    ComparisonOperator.fromSymbol(argument(query.arguments(), 1));
                }
            }
        } catch (IllegalArgumentException exception) {
            throw badRequest("Invalid rule query: " + exception.getMessage());
        }
    }

    private static void requireArgumentCount(List<String> arguments, int expected) {
        if (arguments == null || arguments.size() != expected) {
            throw new IllegalArgumentException("Expected " + expected + " arguments");
        }
    }

    private static String argument(List<String> arguments, int index) {
        if (arguments == null || index >= arguments.size()) {
            throw new IllegalArgumentException("Missing query argument at index " + index);
        }
        String value = arguments.get(index);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Query argument must not be blank");
        }
        return value;
    }

    private static Long parseLongOrNull(String value) {
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static UUID parseUuidOrNull(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
