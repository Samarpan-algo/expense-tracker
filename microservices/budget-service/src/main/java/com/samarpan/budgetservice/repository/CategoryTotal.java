package com.samarpan.budgetservice.repository;

import com.samarpan.budgetservice.entity.Category;

import java.math.BigDecimal;

/**
 * Interface projection: Spring Data fills it from the "AS category" / "AS total"
 * aliases of the GROUP BY query in ExpenseRecordRepository.
 */
public interface CategoryTotal {
    Category getCategory();
    BigDecimal getTotal();
}
