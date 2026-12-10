package com.samarpan.budgetservice.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/** Body of PUT /api/budgets/{category}, e.g. {"monthlyLimit": 5000}. */
public record BudgetRequest(@NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal monthlyLimit) {
}
