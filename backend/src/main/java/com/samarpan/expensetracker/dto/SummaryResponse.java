package com.samarpan.expensetracker.dto;

import com.samarpan.expensetracker.entity.Category;

import java.math.BigDecimal;
import java.util.Map;

public record SummaryResponse(String month, BigDecimal total, Map<Category, BigDecimal> byCategory) {
}
