package com.samarpan.expenseservice.service;

import com.samarpan.expenseservice.dto.ExpenseRequest;
import com.samarpan.expenseservice.dto.ExpenseResponse;
import com.samarpan.expenseservice.dto.SummaryResponse;
import com.samarpan.expenseservice.entity.Category;
import com.samarpan.expenseservice.entity.Expense;
import com.samarpan.expenseservice.entity.ExpenseSource;
import com.samarpan.expenseservice.event.ExpenseEvent;
import com.samarpan.expenseservice.exception.ResourceNotFoundException;
import com.samarpan.expenseservice.repository.CategoryTotal;
import com.samarpan.expenseservice.repository.ExpenseRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * All methods work only on the given user's expenses.
 * userId comes from the X-User-Id header, which only the gateway sets (from the JWT).
 */
@Service
public class ExpenseService {

    private static final String DEFAULT_CURRENCY = "INR";

    private final ExpenseRepository expenseRepository;
    // Spring's in-process event bus. ExpenseEventPublisher picks the event up AFTER the
    // transaction commits and sends it to Kafka.
    private final ApplicationEventPublisher events;

    public ExpenseService(ExpenseRepository expenseRepository, ApplicationEventPublisher events) {
        this.expenseRepository = expenseRepository;
        this.events = events;
    }

    /** month and category are optional (null = no filter). Newest first. */
    @Transactional(readOnly = true)
    public List<ExpenseResponse> list(Long userId, YearMonth month, Category category) {
        LocalDate from = month == null ? null : month.atDay(1);
        LocalDate to = month == null ? null : month.plusMonths(1).atDay(1);

        return expenseRepository.search(userId, from, to, category)
                .stream()
                .map(ExpenseResponse::from)
                .toList();
    }

    @Transactional
    public ExpenseResponse create(Long userId, ExpenseRequest request, ExpenseSource source) {
        Expense expense = new Expense();
        expense.setUserId(userId);
        expense.setSource(source);
        applyRequest(expense, request);
        Expense saved = expenseRepository.save(expense);
        events.publishEvent(ExpenseEvent.of(ExpenseEvent.CREATED, saved));
        return ExpenseResponse.from(saved);
    }

    @Transactional
    public ExpenseResponse update(Long userId, Long id, ExpenseRequest request) {
        Expense expense = findOwnExpense(userId, id);
        applyRequest(expense, request);
        // No save() needed: the entity is managed, Hibernate writes the changes at commit (dirty checking).
        events.publishEvent(ExpenseEvent.of(ExpenseEvent.UPDATED, expense));
        return ExpenseResponse.from(expense);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Expense expense = findOwnExpense(userId, id);
        expenseRepository.delete(expense);
        events.publishEvent(ExpenseEvent.of(ExpenseEvent.DELETED, expense));
    }

    /** Total and per-category totals for one month (defaults to the current month). */
    @Transactional(readOnly = true)
    public SummaryResponse summary(Long userId, YearMonth month) {
        YearMonth target = month == null ? YearMonth.now() : month;
        List<CategoryTotal> rows = expenseRepository.sumByCategory(
                userId, target.atDay(1), target.plusMonths(1).atDay(1));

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
    private Expense findOwnExpense(Long userId, Long id) {
        return expenseRepository.findByIdAndUserId(id, userId)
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
