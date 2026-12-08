package com.samarpan.expensetracker.service;

import com.samarpan.expensetracker.dto.ExpenseRequest;
import com.samarpan.expensetracker.dto.ExpenseResponse;
import com.samarpan.expensetracker.dto.SummaryResponse;
import com.samarpan.expensetracker.entity.Category;
import com.samarpan.expensetracker.entity.Expense;
import com.samarpan.expensetracker.entity.ExpenseSource;
import com.samarpan.expensetracker.entity.User;
import com.samarpan.expensetracker.exception.ResourceNotFoundException;
import com.samarpan.expensetracker.repository.CategoryTotal;
import com.samarpan.expensetracker.repository.ExpenseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** All methods work only on the logged-in user's expenses. */
@Service
public class ExpenseService {

    private static final String DEFAULT_CURRENCY = "INR";

    private final ExpenseRepository expenseRepository;
    private final UserService userService;

    public ExpenseService(ExpenseRepository expenseRepository, UserService userService) {
        this.expenseRepository = expenseRepository;
        this.userService = userService;
    }

    /** month and category are optional (null = no filter). Newest first. */
    @Transactional(readOnly = true)
    public List<ExpenseResponse> list(YearMonth month, Category category) {
        LocalDate from = month == null ? null : month.atDay(1);
        LocalDate to = month == null ? null : month.plusMonths(1).atDay(1);

        return expenseRepository.search(userService.getCurrentUser(), from, to, category)
                .stream()
                .map(ExpenseResponse::from)
                .toList();
    }

    @Transactional
    public ExpenseResponse create(ExpenseRequest request, ExpenseSource source) {
        Expense expense = new Expense();
        expense.setUser(userService.getCurrentUser());
        expense.setSource(source);
        applyRequest(expense, request);
        return ExpenseResponse.from(expenseRepository.save(expense));
    }

    @Transactional
    public ExpenseResponse update(Long id, ExpenseRequest request) {
        Expense expense = findOwnExpense(id);
        applyRequest(expense, request);
        // No save() needed: the entity is managed, Hibernate writes the changes at commit (dirty checking).
        return ExpenseResponse.from(expense);
    }

    @Transactional
    public void delete(Long id) {
        expenseRepository.delete(findOwnExpense(id));
    }

    /** Total and per-category totals for one month (defaults to the current month). */
    @Transactional(readOnly = true)
    public SummaryResponse summary(YearMonth month) {
        YearMonth target = month == null ? YearMonth.now() : month;
        List<CategoryTotal> rows = expenseRepository.sumByCategory(
                userService.getCurrentUser(), target.atDay(1), target.plusMonths(1).atDay(1));

        // EnumMap keeps the categories in enum order: FOOD, TRAVEL, ...
        Map<Category, BigDecimal> byCategory = new EnumMap<>(Category.class);
        BigDecimal total = BigDecimal.ZERO;
        for (CategoryTotal row : rows) {
            byCategory.put(row.getCategory(), row.getTotal());
            total = total.add(row.getTotal());
        }
        return new SummaryResponse(target.toString(), total, byCategory);
    }

    /**
     * Another user's expense gives 404 (not 403): we don't even admit it exists.
     */
    private Expense findOwnExpense(Long id) {
        return expenseRepository.findByIdAndUser(id, userService.getCurrentUser())
                .orElseThrow(() -> new ResourceNotFoundException("Expense " + id + " not found"));
    }

    private void applyRequest(Expense expense, ExpenseRequest request) {
        expense.setAmount(request.amount());
        expense.setMerchant(request.merchant().trim());
        expense.setCategory(request.category());
        expense.setCurrency(request.currency() == null ? DEFAULT_CURRENCY : request.currency());
        expense.setExpenseDate(request.expenseDate());
        expense.setNote(request.note());
    }
}
