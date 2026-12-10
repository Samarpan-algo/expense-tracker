package com.samarpan.budgetservice.service;

import com.samarpan.budgetservice.dto.BudgetResponse;
import com.samarpan.budgetservice.entity.Budget;
import com.samarpan.budgetservice.entity.Category;
import com.samarpan.budgetservice.exception.ResourceNotFoundException;
import com.samarpan.budgetservice.repository.BudgetRepository;
import com.samarpan.budgetservice.repository.CategoryTotal;
import com.samarpan.budgetservice.repository.ExpenseRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final ExpenseRecordRepository expenseRecordRepository;

    public BudgetService(BudgetRepository budgetRepository, ExpenseRecordRepository expenseRecordRepository) {
        this.budgetRepository = budgetRepository;
        this.expenseRecordRepository = expenseRecordRepository;
    }

    /** Every budget of the user, with what was spent in that category in the given month. */
    @Transactional(readOnly = true)
    public List<BudgetResponse> list(Long userId, YearMonth month) {
        YearMonth target = month == null ? YearMonth.now() : month;

        // One GROUP BY query for all categories, then look each budget's category up in the map.
        Map<Category, BigDecimal> spentByCategory = new EnumMap<>(Category.class);
        for (CategoryTotal row : expenseRecordRepository.sumByCategory(
                userId, target.atDay(1), target.plusMonths(1).atDay(1))) {
            spentByCategory.put(row.getCategory(), row.getTotal());
        }

        return budgetRepository.findByUserIdOrderByCategory(userId).stream()
                .map(b -> {
                    BigDecimal spent = spentByCategory.getOrDefault(b.getCategory(), BigDecimal.ZERO);
                    boolean exceeded = spent.compareTo(b.getMonthlyLimit()) > 0;
                    return new BudgetResponse(b.getCategory(), b.getMonthlyLimit(), spent, exceeded);
                })
                .toList();
    }

    /** Create the budget, or change its limit if it already exists. */
    @Transactional
    public void setLimit(Long userId, Category category, BigDecimal monthlyLimit) {
        Budget budget = budgetRepository.findByUserIdAndCategory(userId, category).orElseGet(() -> {
            Budget fresh = new Budget();
            fresh.setUserId(userId);
            fresh.setCategory(category);
            return fresh;
        });
        budget.setMonthlyLimit(monthlyLimit);
        budgetRepository.save(budget);
    }

    @Transactional
    public void delete(Long userId, Category category) {
        Budget budget = budgetRepository.findByUserIdAndCategory(userId, category)
                .orElseThrow(() -> new ResourceNotFoundException("No budget for " + category));
        budgetRepository.delete(budget);
    }
}
