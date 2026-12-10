package com.samarpan.gateway.exception;

import com.samarpan.gateway.dto.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;

/**
 * When the gateway cannot reach a service (stopped, restarting, unknown host, connection refused),
 * the HTTP client throws ResourceAccessException. Without this handler the client gets a plain 500.
 * We answer 503 in the usual JSON error format instead.
 */
@RestControllerAdvice
public class GatewayExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GatewayExceptionHandler.class);

    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<ErrorResponse> serviceDown(ResourceAccessException ex) {
        log.warn("Downstream service unreachable: {}", ex.getMessage());
        HttpStatus status = HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(status)
                .body(ErrorResponse.of(status.value(), status.getReasonPhrase(), "Service temporarily unavailable"));
    }
}
