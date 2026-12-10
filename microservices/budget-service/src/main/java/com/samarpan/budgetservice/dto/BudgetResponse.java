package com.samarpan.budgetservice.dto;

import com.samarpan.budgetservice.entity.Category;

import java.math.BigDecimal;

/** One budget with how much was spent in the asked month. exceeded = spent > monthlyLimit. */
public record BudgetResponse(Category category, BigDecimal monthlyLimit, BigDecimal spent, boolean exceeded) {
}
