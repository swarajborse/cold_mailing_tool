package com.founderreach.exception;

public class SafetyGuardException extends RuntimeException {
    public SafetyGuardException(String message) {
        super(message);
    }
}
