package com.samarpan.expensetracker.dto;

public record AuthResponse(String accessToken, String refreshToken, String username) {
}
