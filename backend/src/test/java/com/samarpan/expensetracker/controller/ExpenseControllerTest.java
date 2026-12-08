package com.samarpan.expensetracker.controller;

import com.samarpan.expensetracker.config.SecurityConfig;
import com.samarpan.expensetracker.dto.ExpenseResponse;
import com.samarpan.expensetracker.entity.Category;
import com.samarpan.expensetracker.entity.ExpenseSource;
import com.samarpan.expensetracker.exception.ResourceNotFoundException;
import com.samarpan.expensetracker.security.CustomUserDetailsService;
import com.samarpan.expensetracker.security.JsonAuthenticationEntryPoint;
import com.samarpan.expensetracker.security.JwtService;
import com.samarpan.expensetracker.service.ExpenseService;
import com.samarpan.expensetracker.service.SmsParserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web layer only: real controller + real SecurityConfig + real GlobalExceptionHandler,
 * services are Mockito mocks. No database is started.
 */
@WebMvcTest(ExpenseController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class})
class ExpenseControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean ExpenseService expenseService;
    @MockitoBean SmsParserService smsParserService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService userDetailsService;

    @Test
    void requestWithoutTokenGets401Json() throws Exception {
        mockMvc.perform(get("/api/expenses"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    @Test
    @WithMockUser(username = "alice")
    void listPassesFiltersAndReturnsJson() throws Exception {
        when(expenseService.list(YearMonth.of(2026, 12), Category.FOOD)).thenReturn(List.of(
                new ExpenseResponse(1L, new BigDecimal("450.00"), "Swiggy", Category.FOOD, "INR",
                        LocalDate.of(2026, 12, 8), null, ExpenseSource.SMS, LocalDateTime.now())));

        mockMvc.perform(get("/api/expenses").param("month", "2026-12").param("category", "FOOD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].merchant").value("Swiggy"))
                .andExpect(jsonPath("$[0].amount").value(450.00));
    }

    @Test
    @WithMockUser(username = "alice")
    void invalidBodyGets400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": -5, \"merchant\": \"\", \"category\": \"FOOD\", \"expenseDate\": \"2026-12-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("amount: must be greater than 0; merchant: must not be blank"));

        verify(expenseService, never()).create(any(), any());
    }

    @Test
    @WithMockUser(username = "alice")
    void updatingMissingExpenseGets404() throws Exception {
        when(expenseService.update(eq(42L), any())).thenThrow(new ResourceNotFoundException("Expense 42 not found"));

        mockMvc.perform(put("/api/expenses/42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 10, \"merchant\": \"x\", \"category\": \"OTHER\", \"expenseDate\": \"2026-12-01\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Expense 42 not found"));
    }
}
