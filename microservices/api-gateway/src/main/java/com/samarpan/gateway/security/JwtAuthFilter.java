package com.samarpan.gateway.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.samarpan.gateway.dto.ErrorResponse;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

/**
 * Runs once for every request that reaches the gateway, before it is routed.
 *
 * 1. ALWAYS removes any X-User-Id header sent by the client (even on public URLs),
 *    so nobody can pretend to be another user.
 * 2. Public: static files and /api/auth/**. Everything else under /api/ needs a valid JWT.
 * 3. After the JWT is checked, adds X-User-Id with the id from the token.
 *    The services behind the gateway trust this header, because only the gateway can reach them.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    public static final String USER_HEADER = "X-User-Id";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final ObjectMapper objectMapper;

    public JwtAuthFilter(JwtService jwtService, ObjectMapper objectMapper) {
        this.jwtService = jwtService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        boolean isPublic = !path.startsWith("/api/") || path.startsWith("/api/auth/");
        if (isPublic) {
            filterChain.doFilter(new UserIdHeaderRequest(request, null), response); // header removed
            return;
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            reject(response, "Authentication required");
            return;
        }

        Long userId;
        try {
            userId = jwtService.extractUserId(header.substring(BEARER_PREFIX.length()));
        } catch (ExpiredJwtException e) {
            // 401 (not 500) so the frontend knows to call /api/auth/refresh
            reject(response, "Access token expired");
            return;
        } catch (JwtException | IllegalArgumentException e) {
            reject(response, "Invalid access token");
            return;
        }

        filterChain.doFilter(new UserIdHeaderRequest(request, userId), response);
    }

    /** 401 in the same JSON format the services use: {timestamp, status, error, message}. */
    private void reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(),
                ErrorResponse.of(401, HttpStatus.UNAUTHORIZED.getReasonPhrase(), message));
    }

    /**
     * A request headers can't be changed directly, so we wrap it.
     * The wrapper hides the client's X-User-Id and, if userId is not null, shows ours instead.
     */
    static class UserIdHeaderRequest extends HttpServletRequestWrapper {

        private final Long userId;

        UserIdHeaderRequest(HttpServletRequest request, Long userId) {
            super(request);
            this.userId = userId;
        }

        private static boolean isUserHeader(String name) {
            return USER_HEADER.equalsIgnoreCase(name); // header names are case-insensitive
        }

        @Override
        public String getHeader(String name) {
            if (isUserHeader(name)) {
                return userId == null ? null : userId.toString();
            }
            return super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (isUserHeader(name)) {
                return userId == null ? Collections.emptyEnumeration()
                        : Collections.enumeration(List.of(userId.toString()));
            }
            return super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            List<String> names = Collections.list(super.getHeaderNames()).stream()
                    .filter(name -> !isUserHeader(name))
                    .collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));
            if (userId != null) {
                names.add(USER_HEADER);
            }
            return Collections.enumeration(names);
        }
    }
}
