package com.houarizegai.calculator.engine;

import com.houarizegai.calculator.engine.format.DisplayFormatter;
import com.houarizegai.calculator.engine.model.ErrorCode;
import com.houarizegai.calculator.engine.model.Result;

/**
 * Calculator state machine with no Swing/AWT dependency.
 *
 * After an error every command except {@link #pressClear()}, {@link #pressDigit(int)} and
 * {@link #pressPoint()} is ignored and keeps returning the error; a digit or point starts a fresh entry.
 */
public class CalculatorEngine {

    private static final String BINARY_OPERATORS = "+-*/%^";
    private static final char NO_OPERATOR = ' ';
    private static final int MAX_INPUT_DIGITS = 15;

    private CalculatorState state = CalculatorState.ENTERING_NUMBER;
    private String display = "0";
    private char pendingOperator = NO_OPERATOR;
    private double accumulator = 0;
    private Result lastError;

    public static Result calculate(double firstNumber, double secondNumber, char operator) {
        switch (operator) {
            case '+':
                return finish(firstNumber + secondNumber);
            case '-':
                return finish(firstNumber - secondNumber);
            case '*':
                return finish(firstNumber * secondNumber);
            case '/':
                return secondNumber == 0 ? Result.error(ErrorCode.DIV_BY_ZERO) : finish(firstNumber / secondNumber);
            case '%':
                return secondNumber == 0 ? Result.error(ErrorCode.DIV_BY_ZERO) : finish(firstNumber % secondNumber);
            case '^':
                if (firstNumber == 0 && secondNumber < 0) {
                    return Result.error(ErrorCode.DIV_BY_ZERO);
                }
                return finish(Math.pow(firstNumber, secondNumber));
            default:
                return finish(secondNumber);
        }
    }

    public Result pressDigit(int digit) {
        if (digit < 0 || digit > 9) {
            throw new IllegalArgumentException("Digit must be 0-9: " + digit);
        }
        recoverFromError();

        if (state == CalculatorState.ENTERING_NUMBER) {
            if (display.equals("0")) {
                display = String.valueOf(digit);
            } else if (countDigits(display) < MAX_INPUT_DIGITS) {
                display += digit;
            }
        } else {
            display = String.valueOf(digit);
            state = CalculatorState.ENTERING_NUMBER;
        }
        return current();
    }

    public Result pressPoint() {
        recoverFromError();

        if (state == CalculatorState.ENTERING_NUMBER) {
            if (!display.contains(".")) {
                display += ".";
            }
        } else {
            display = "0.";
            state = CalculatorState.ENTERING_NUMBER;
        }
        return current();
    }

    public Result pressOperator(char operator) {
        if (BINARY_OPERATORS.indexOf(operator) < 0) {
            throw new IllegalArgumentException("Unsupported operator: " + operator);
        }
        if (state == CalculatorState.ERROR) {
            return lastError;
        }
        if (state == CalculatorState.OPERATOR_PENDING) {
            pendingOperator = operator;
            return current();
        }
        return applyPending(operator, CalculatorState.OPERATOR_PENDING);
    }

    public Result pressEquals() {
        if (state == CalculatorState.ERROR) {
            return lastError;
        }
        if (state == CalculatorState.OPERATOR_PENDING) {
            return current();
        }
        return applyPending(NO_OPERATOR, CalculatorState.SHOWING_RESULT);
    }

    public Result pressSqrt() {
        if (state == CalculatorState.ERROR) {
            return lastError;
        }
        if (state == CalculatorState.OPERATOR_PENDING) {
            return current();
        }

        double input = parseDisplay();
        if (input < 0) {
            return fail(Result.error(ErrorCode.INVALID_DOMAIN));
        }
        return showResult(finish(Math.sqrt(input)));
    }

    public Result pressLn() {
        if (state == CalculatorState.ERROR) {
            return lastError;
        }
        if (state == CalculatorState.OPERATOR_PENDING) {
            return current();
        }

        double input = parseDisplay();
        if (input <= 0) {
            return fail(Result.error(ErrorCode.INVALID_DOMAIN));
        }
        return showResult(finish(Math.log(input)));
    }

    public Result pressBackspace() {
        if (state == CalculatorState.ERROR) {
            return lastError;
        }
        if (state != CalculatorState.ENTERING_NUMBER) {
            return current();
        }

        String shortened = display.substring(0, display.length() - 1);
        display = (shortened.isEmpty() || shortened.equals("-") || shortened.equals("-0")) ? "0" : shortened;
        return current();
    }

    public Result pressClear() {
        state = CalculatorState.ENTERING_NUMBER;
        display = "0";
        pendingOperator = NO_OPERATOR;
        accumulator = 0;
        lastError = null;
        return current();
    }

    public String getDisplay() {
        return display;
    }

    public CalculatorState getState() {
        return state;
    }

    private Result applyPending(char nextOperator, CalculatorState nextState) {
        Result result = calculate(accumulator, parseDisplay(), pendingOperator);
        if (result.isError()) {
            return fail(result);
        }

        accumulator = result.getValue();
        display = result.getDisplayText();
        pendingOperator = nextOperator;
        state = nextState;
        return result;
    }

    private Result showResult(Result result) {
        if (result.isError()) {
            return fail(result);
        }

        display = result.getDisplayText();
        state = CalculatorState.SHOWING_RESULT;
        return result;
    }

    private Result fail(Result error) {
        state = CalculatorState.ERROR;
        display = error.getDisplayText();
        pendingOperator = NO_OPERATOR;
        accumulator = 0;
        lastError = error;
        return error;
    }

    private void recoverFromError() {
        if (state == CalculatorState.ERROR) {
            pressClear();
        }
    }

    private Result current() {
        return state == CalculatorState.ERROR ? lastError : Result.success(parseDisplay(), display);
    }

    private double parseDisplay() {
        return Double.parseDouble(display);
    }

    private static int countDigits(String text) {
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            if (Character.isDigit(text.charAt(i))) {
                count++;
            }
        }
        return count;
    }

    private static Result finish(double value) {
        if (Double.isNaN(value)) {
            return Result.error(ErrorCode.INVALID_DOMAIN);
        }
        if (Double.isInfinite(value)) {
            return Result.error(ErrorCode.OVERFLOW);
        }
        return Result.success(value, DisplayFormatter.format(value));
    }
}
