package com.samarpan.expensetracker.dto;

import java.time.LocalDateTime;

// No password here: DTOs decide exactly what leaves the API.
public record UserResponse(Long id, String username, String email, String fullName, LocalDateTime createdAt) {
}
