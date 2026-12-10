package com.samarpan.expenseservice.repository;

import com.samarpan.expenseservice.entity.Category;

import java.math.BigDecimal;

/**
 * Interface projection: Spring Data fills it from the "AS category" / "AS total"
 * aliases of the GROUP BY query in ExpenseRepository.
 */
public interface CategoryTotal {
    Category getCategory();
    BigDecimal getTotal();
}
