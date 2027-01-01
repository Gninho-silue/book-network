package com.example.book_network.exception;

public class TooManyAttemptsException extends RuntimeException {
    public TooManyAttemptsException(String msg) {
        super(msg);
    }
}
