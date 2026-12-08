package com.samarpan.expensetracker.controller;

import com.samarpan.expensetracker.dto.ExpenseRequest;
import com.samarpan.expensetracker.dto.ExpenseResponse;
import com.samarpan.expensetracker.dto.SmsRequest;
import com.samarpan.expensetracker.dto.SummaryResponse;
import com.samarpan.expensetracker.entity.Category;
import com.samarpan.expensetracker.entity.ExpenseSource;
import com.samarpan.expensetracker.service.ExpenseService;
import com.samarpan.expensetracker.service.SmsParserService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;

/** Every endpoint here needs a valid JWT; the owner always comes from the token. */
@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;
    private final SmsParserService smsParserService;

    public ExpenseController(ExpenseService expenseService, SmsParserService smsParserService) {
        this.expenseService = expenseService;
        this.smsParserService = smsParserService;
    }

    // GET /api/expenses?month=2026-12&category=FOOD  (both optional)
    @GetMapping
    public List<ExpenseResponse> list(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month,
            @RequestParam(required = false) Category category) {
        return expenseService.list(month, category);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse create(@Valid @RequestBody ExpenseRequest request) {
        return expenseService.create(request, ExpenseSource.MANUAL);
    }

    @PutMapping("/{id}")
    public ExpenseResponse update(@PathVariable Long id, @Valid @RequestBody ExpenseRequest request) {
        return expenseService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        expenseService.delete(id);
    }

    // GET /api/expenses/summary?month=2026-12  (defaults to the current month)
    @GetMapping("/summary")
    public SummaryResponse summary(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        return expenseService.summary(month);
    }

    // POST /api/expenses/from-sms  {"message": "Rs.450 spent on your card at Swiggy on 08-12-2026"}
    @PostMapping("/from-sms")
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse fromSms(@Valid @RequestBody SmsRequest request) {
        ExpenseRequest parsed = smsParserService.parse(request.message());
        return expenseService.create(parsed, ExpenseSource.SMS);
    }
}
