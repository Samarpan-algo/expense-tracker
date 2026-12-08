package com.samarpan.expensetracker.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.samarpan.expensetracker.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Writes a 401 JSON error. Spring Security calls it when a protected URL is hit
 * without authentication; JwtAuthFilter calls it for a bad/expired token.
 */
@Component
public class JsonAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    public JsonAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        // Our filter uses BadCredentialsException with a specific message; anything else means "no token".
        String message = authException instanceof BadCredentialsException
                ? authException.getMessage()
                : "Authentication required";

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(),
                ErrorResponse.of(401, HttpStatus.UNAUTHORIZED.getReasonPhrase(), message));
    }
}
