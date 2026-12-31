package ru.skypro.recommendation.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.skypro.recommendation.dto.RuleListResponse;
import ru.skypro.recommendation.dto.RuleRequest;
import ru.skypro.recommendation.dto.RuleResponse;
import ru.skypro.recommendation.dto.RuleStatsResponse;
import ru.skypro.recommendation.service.RuleService;

@RestController
@RequestMapping("/rule")
public class RuleController {

    private final RuleService ruleService;

    public RuleController(RuleService ruleService) {
        this.ruleService = ruleService;
    }

    @PostMapping
    public RuleResponse createRule(@Valid @RequestBody RuleRequest request) {
        return ruleService.createRule(request);
    }

    @GetMapping
    public RuleListResponse getAllRules() {
        return ruleService.getAllRules();
    }

    @GetMapping("/stats")
    public RuleStatsResponse getStats() {
        return ruleService.getStats();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRule(@PathVariable String id) {
        ruleService.deleteRule(id);
        return ResponseEntity.noContent().build();
    }
}
