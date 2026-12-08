package com.samarpan.expensetracker.exception;

/** HTTP 422 - the SMS is not a debit/spend message, or no amount could be found. */
public class SmsParsingException extends RuntimeException {

    public SmsParsingException(String message) {
        super(message);
    }

    public SmsParsingException(String message, Throwable cause) {
        super(message, cause);
    }
}
