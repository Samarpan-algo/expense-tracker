package com.samarpan.expensetracker.dto;

import com.samarpan.expensetracker.entity.Category;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Body for creating/updating an expense. The owner is never taken from here, only from the JWT. */
public record ExpenseRequest(
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @NotBlank @Size(max = 100) String merchant,
        @NotNull Category category,
        @Pattern(regexp = "[A-Z]{3}", message = "must be a 3-letter code like INR") String currency,
        @NotNull @PastOrPresent LocalDate expenseDate,
        @Size(max = 255) String note
) {
}
