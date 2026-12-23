package com.houarizegai.calculator.engine.model;

import java.util.Objects;

public final class Result {

    private final double value;
    private final String displayText;
    private final ErrorCode errorCode;

    private Result(double value, String displayText, ErrorCode errorCode) {
        this.value = value;
        this.displayText = displayText;
        this.errorCode = errorCode;
    }

    public static Result success(double value, String displayText) {
        return new Result(value, Objects.requireNonNull(displayText), null);
    }

    public static Result error(ErrorCode errorCode) {
        return error(errorCode, errorCode.getDefaultMessage());
    }

    public static Result error(ErrorCode errorCode, String message) {
        return new Result(Double.NaN, Objects.requireNonNull(message), Objects.requireNonNull(errorCode));
    }

    public boolean isSuccess() {
        return errorCode == null;
    }

    public boolean isError() {
        return errorCode != null;
    }

    /** Numeric value of a success result; NaN for errors. */
    public double getValue() {
        return value;
    }

    /** Text the UI should show: the formatted number for a success, the message for an error. */
    public String getDisplayText() {
        return displayText;
    }

    /** Error code of an error result; null for a success. */
    public ErrorCode getErrorCode() {
        return errorCode;
    }

    @Override
    public String toString() {
        return isSuccess() ? "Success(" + displayText + ")" : "Error(" + errorCode + ", " + displayText + ")";
    }
}
