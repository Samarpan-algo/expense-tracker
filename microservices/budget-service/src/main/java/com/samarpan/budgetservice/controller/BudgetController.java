package com.samarpan.budgetservice.controller;

import com.samarpan.budgetservice.dto.BudgetRequest;
import com.samarpan.budgetservice.dto.BudgetResponse;
import com.samarpan.budgetservice.entity.Category;
import com.samarpan.budgetservice.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;

/** The user always comes from X-User-Id, which only the gateway sets (from the JWT). */
@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private static final String USER_HEADER = "X-User-Id";

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    // GET /api/budgets?month=2026-12  (defaults to the current month)
    @GetMapping
    public List<BudgetResponse> list(
            @RequestHeader(USER_HEADER) Long userId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        return budgetService.list(userId, month);
    }

    // PUT /api/budgets/FOOD  {"monthlyLimit": 5000}
    @PutMapping("/{category}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setLimit(@RequestHeader(USER_HEADER) Long userId, @PathVariable Category category,
                         @Valid @RequestBody BudgetRequest request) {
        budgetService.setLimit(userId, category, request.monthlyLimit());
    }

    @DeleteMapping("/{category}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader(USER_HEADER) Long userId, @PathVariable Category category) {
        budgetService.delete(userId, category);
    }
}
