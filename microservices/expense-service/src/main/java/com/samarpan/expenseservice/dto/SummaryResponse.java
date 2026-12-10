package com.samarpan.expenseservice.dto;

import com.samarpan.expenseservice.entity.Category;

import java.math.BigDecimal;
import java.util.Map;

public record SummaryResponse(String month, BigDecimal total, Map<Category, BigDecimal> byCategory) {
}
