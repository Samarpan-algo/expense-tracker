package com.samarpan.expenseservice.event;

import com.samarpan.expenseservice.entity.Category;
import com.samarpan.expenseservice.entity.Expense;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * The message sent to the Kafka topic "expense-events" (as JSON), e.g.
 * {"type":"CREATED","expenseId":5,"userId":1,"category":"FOOD","amount":450.00,"expenseDate":"2026-12-08"}
 */
public record ExpenseEvent(String type, Long expenseId, Long userId, Category category,
                           BigDecimal amount, LocalDate expenseDate) {

    public static final String CREATED = "CREATED";
    public static final String UPDATED = "UPDATED";
    public static final String DELETED = "DELETED";

    public static ExpenseEvent of(String type, Expense e) {
        return new ExpenseEvent(type, e.getId(), e.getUserId(), e.getCategory(), e.getAmount(), e.getExpenseDate());
    }
}
