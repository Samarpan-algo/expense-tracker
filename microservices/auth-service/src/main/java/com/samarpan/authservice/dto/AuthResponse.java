package com.samarpan.authservice.dto;

public record AuthResponse(String accessToken, String refreshToken, String username) {
}
