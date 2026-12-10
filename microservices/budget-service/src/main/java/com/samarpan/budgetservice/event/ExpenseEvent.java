package com.samarpan.budgetservice.event;

import com.samarpan.budgetservice.entity.Category;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * The JSON message read from the Kafka topic "expense-events".
 * This is budget-service's own copy of the class (no shared library between services):
 * only the JSON shape has to match what expense-service sends.
 */
public record ExpenseEvent(String type, Long expenseId, Long userId, Category category,
                           BigDecimal amount, LocalDate expenseDate) {
}
