package com.houarizegai.calculator.engine.model;

public enum ErrorCode {
    DIV_BY_ZERO("Cannot divide by 0"),
    INVALID_DOMAIN("Invalid input"),
    OVERFLOW("Overflow");

    private final String defaultMessage;

    ErrorCode(String defaultMessage) {
        this.defaultMessage = defaultMessage;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
