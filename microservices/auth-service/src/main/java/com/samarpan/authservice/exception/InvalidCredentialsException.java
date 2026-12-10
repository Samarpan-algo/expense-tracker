package com.samarpan.authservice.exception;

/** HTTP 401 - wrong username or password on login. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Invalid username or password");
    }
}
