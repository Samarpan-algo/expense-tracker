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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock ExpenseRepository expenseRepository;
    @Mock UserService userService;

    @InjectMocks ExpenseService expenseService;

    private final User alice = new User();

    @BeforeEach
    void loggedInAsAlice() {
        alice.setUsername("alice");
        when(userService.getCurrentUser()).thenReturn(alice);
    }

    @Test
    void createSavesExpenseForLoggedInUserWithDefaultCurrency() {
        when(expenseRepository.save(any(Expense.class))).thenAnswer(inv -> inv.getArgument(0));
        ExpenseRequest request = new ExpenseRequest(new BigDecimal("450.00"), " Swiggy ", Category.FOOD,
                null, LocalDate.of(2026, 12, 8), null);

        ExpenseResponse response = expenseService.create(request, ExpenseSource.SMS);

        ArgumentCaptor<Expense> saved = ArgumentCaptor.forClass(Expense.class);
        verify(expenseRepository).save(saved.capture());
        assertThat(saved.getValue().getUser()).isSameAs(alice);       // owner comes from the token
        assertThat(response.merchant()).isEqualTo("Swiggy");           // trimmed
        assertThat(response.currency()).isEqualTo("INR");
        assertThat(response.source()).isEqualTo(ExpenseSource.SMS);
    }

    @Test
    void updatingAnotherUsersExpenseGivesNotFound() {
        // The repository only searches alice's rows, so bob's expense 99 is "not found".
        when(expenseRepository.findByIdAndUser(99L, alice)).thenReturn(Optional.empty());
        ExpenseRequest request = new ExpenseRequest(BigDecimal.ONE, "x", Category.OTHER,
                "INR", LocalDate.now(), null);

        assertThatThrownBy(() -> expenseService.update(99L, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void summaryAddsUpCategoryTotals() {
        YearMonth december = YearMonth.of(2026, 12);
        when(expenseRepository.sumByCategory(alice, december.atDay(1), LocalDate.of(2027, 1, 1)))
                .thenReturn(List.of(total(Category.FOOD, "1200.00"), total(Category.TRAVEL, "300.50")));

        SummaryResponse summary = expenseService.summary(december);

        assertThat(summary.month()).isEqualTo("2026-12");
        assertThat(summary.total()).isEqualByComparingTo("1500.50");
        assertThat(summary.byCategory()).containsEntry(Category.FOOD, new BigDecimal("1200.00"))
                .containsEntry(Category.TRAVEL, new BigDecimal("300.50"))
                .hasSize(2);
    }

    private static CategoryTotal total(Category category, String amount) {
        return new CategoryTotal() {
            public Category getCategory() { return category; }
            public BigDecimal getTotal() { return new BigDecimal(amount); }
        };
    }
}
