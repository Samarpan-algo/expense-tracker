package com.samarpan.expenseservice.controller;

import com.samarpan.expenseservice.dto.ExpenseRequest;
import com.samarpan.expenseservice.dto.ExpenseResponse;
import com.samarpan.expenseservice.dto.SmsRequest;
import com.samarpan.expenseservice.dto.SummaryResponse;
import com.samarpan.expenseservice.entity.Category;
import com.samarpan.expenseservice.entity.ExpenseSource;
import com.samarpan.expenseservice.service.ExpenseService;
import com.samarpan.expenseservice.service.SmsParserService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;

/**
 * The owner always comes from the X-User-Id header. Only the gateway can set it
 * (it removes any X-User-Id sent by the client, then adds the one from the JWT).
 */
@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    private static final String USER_HEADER = "X-User-Id";

    private final ExpenseService expenseService;
    private final SmsParserService smsParserService;

    public ExpenseController(ExpenseService expenseService, SmsParserService smsParserService) {
        this.expenseService = expenseService;
        this.smsParserService = smsParserService;
    }

    // GET /api/expenses?month=2026-12&category=FOOD  (both optional)
    @GetMapping
    public List<ExpenseResponse> list(
            @RequestHeader(USER_HEADER) Long userId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month,
            @RequestParam(required = false) Category category) {
        return expenseService.list(userId, month, category);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse create(@RequestHeader(USER_HEADER) Long userId,
                                  @Valid @RequestBody ExpenseRequest request) {
        return expenseService.create(userId, request, ExpenseSource.MANUAL);
    }

    @PutMapping("/{id}")
    public ExpenseResponse update(@RequestHeader(USER_HEADER) Long userId, @PathVariable Long id,
                                  @Valid @RequestBody ExpenseRequest request) {
        return expenseService.update(userId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader(USER_HEADER) Long userId, @PathVariable Long id) {
        expenseService.delete(userId, id);
    }

    // GET /api/expenses/summary?month=2026-12  (defaults to the current month)
    @GetMapping("/summary")
    public SummaryResponse summary(
            @RequestHeader(USER_HEADER) Long userId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        return expenseService.summary(userId, month);
    }

    // POST /api/expenses/from-sms  {"message": "Rs.450 spent on your card at Swiggy on 08-12-2026"}
    @PostMapping("/from-sms")
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse fromSms(@RequestHeader(USER_HEADER) Long userId,
                                   @Valid @RequestBody SmsRequest request) {
        ExpenseRequest parsed = smsParserService.parse(request.message());
        return expenseService.create(userId, parsed, ExpenseSource.SMS);
    }
}
