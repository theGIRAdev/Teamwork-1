package ru.skypro.recommendation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import ru.skypro.recommendation.model.QueryType;

import java.util.List;

public record RuleQueryDto(
        @NotNull QueryType query,
        @NotNull List<@NotBlank String> arguments,
        boolean negate
) {
}
