package com.samarpan.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.uri;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.cloud.gateway.server.mvc.predicate.GatewayRequestPredicates.path;

/**
 * Gateway routes: which URL goes to which service.
 * The path is forwarded unchanged, e.g. /api/expenses/5 -> http://expense-service:8082/api/expenses/5
 * Anything not matched here (/, /dashboard.html, /js/...) is served from src/main/resources/static.
 */
@Configuration
public class RoutesConfig {

    @Bean
    public RouterFunction<ServerResponse> authServiceRoute(@Value("${app.services.auth-url}") String url) {
        return route("auth-service")
                .route(path("/api/auth/**", "/api/users/**"), http())
                .before(uri(url))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> expenseServiceRoute(@Value("${app.services.expense-url}") String url) {
        return route("expense-service")
                .route(path("/api/expenses", "/api/expenses/**"), http())
                .before(uri(url))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> budgetServiceRoute(@Value("${app.services.budget-url}") String url) {
        return route("budget-service")
                .route(path("/api/budgets", "/api/budgets/**"), http())
                .before(uri(url))
                .build();
    }
}
