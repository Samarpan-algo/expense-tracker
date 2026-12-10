package com.samarpan.expenseservice.dto;

import com.samarpan.expenseservice.entity.Category;
import com.samarpan.expenseservice.entity.Expense;
import com.samarpan.expenseservice.entity.ExpenseSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ExpenseResponse(
        Long id,
        BigDecimal amount,
        String merchant,
        Category category,
        String currency,
        LocalDate expenseDate,
        String note,
        ExpenseSource source,
        LocalDateTime createdAt
) {
    /** Entity -> DTO. The User is left out on purpose. */
    public static ExpenseResponse from(Expense e) {
        return new ExpenseResponse(e.getId(), e.getAmount(), e.getMerchant(), e.getCategory(),
                e.getCurrency(), e.getExpenseDate(), e.getNote(), e.getSource(), e.getCreatedAt());
    }
}
