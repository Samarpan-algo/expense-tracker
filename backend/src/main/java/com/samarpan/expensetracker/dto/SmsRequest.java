package com.samarpan.expensetracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SmsRequest(@NotBlank @Size(max = 1000) String message) {
}
