package com.houarizegai.calculator.engine;

import com.houarizegai.calculator.engine.model.ErrorCode;
import com.houarizegai.calculator.engine.model.Result;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalculatorEngineTest {

    private CalculatorEngine engine;

    @BeforeEach
    void setUp() {
        engine = new CalculatorEngine();
    }

    private void enter(String number) {
        for (char c : number.toCharArray()) {
            if (c == '.') {
                engine.pressPoint();
            } else {
                engine.pressDigit(c - '0');
            }
        }
    }

    private Result compute(String first, char operator, String second) {
        enter(first);
        engine.pressOperator(operator);
        enter(second);
        return engine.pressEquals();
    }

    @ParameterizedTest
    @CsvSource({"3,5,+,8", "2,8,-,-6", "44.5,10,*,445", "320,5,/,64", "3,5,%,3", "5,3,^,125"})
    void calculateAppliesOperator(double first, double second, char operator, double expected) {
        Result result = CalculatorEngine.calculate(first, second, operator);

        assertTrue(result.isSuccess());
        assertEquals(expected, result.getValue());
    }

    @Test
    void calculateWithUnknownOperatorReturnsSecondNumber() {
        assertEquals(7, CalculatorEngine.calculate(3, 7, ' ').getValue());
    }

    @Test
    void startsAtZero() {
        assertEquals("0", engine.getDisplay());
        assertEquals(CalculatorState.ENTERING_NUMBER, engine.getState());
    }

    @Test
    void digitsAreConcatenatedAndLeadingZeroIsReplaced() {
        enter("0");
        assertEquals("0", engine.getDisplay());
        enter("123");
        assertEquals("123", engine.getDisplay());
    }

    @Test
    void pointIsAddedOnlyOnce() {
        enter("1.5.2");
        assertEquals("1.52", engine.getDisplay());
    }

    @Test
    void pointOnFreshEntryStartsWithZero() {
        engine.pressPoint();
        assertEquals("0.", engine.getDisplay());
    }

    @Test
    void inputIsLimitedToFifteenDigits() {
        enter("12345678901234567890");
        assertEquals("123456789012345", engine.getDisplay());
    }

    @Test
    void rejectsInvalidDigitAndOperator() {
        assertThrows(IllegalArgumentException.class, () -> engine.pressDigit(10));
        assertThrows(IllegalArgumentException.class, () -> engine.pressDigit(-1));
        assertThrows(IllegalArgumentException.class, () -> engine.pressOperator('x'));
    }

    @Test
    void simpleAddition() {
        Result result = compute("12", '+', "30");

        assertTrue(result.isSuccess());
        assertEquals("42", result.getDisplayText());
        assertEquals(42, result.getValue());
        assertEquals(CalculatorState.SHOWING_RESULT, engine.getState());
    }

    @Test
    void chainedOperationsEvaluateLeftToRight() {
        enter("2");
        engine.pressOperator('+');
        enter("3");
        engine.pressOperator('*');
        assertEquals("5", engine.getDisplay());
        enter("4");
        assertEquals("20", engine.pressEquals().getDisplayText());
    }

    @Test
    void changingOperatorWhilePendingReplacesIt() {
        enter("9");
        engine.pressOperator('+');
        assertEquals(CalculatorState.OPERATOR_PENDING, engine.getState());
        engine.pressOperator('-');
        enter("4");
        assertEquals("5", engine.pressEquals().getDisplayText());
    }

    @Test
    void equalsWhileOperatorPendingIsIgnored() {
        enter("9");
        engine.pressOperator('+');

        Result result = engine.pressEquals();

        assertEquals("9", result.getDisplayText());
        assertEquals(CalculatorState.OPERATOR_PENDING, engine.getState());
    }

    @Test
    void operatorAfterResultContinuesFromResult() {
        compute("6", '*', "7");
        engine.pressOperator('-');
        enter("2");
        assertEquals("40", engine.pressEquals().getDisplayText());
    }

    @Test
    void digitAfterResultStartsNewNumber() {
        compute("6", '*', "7");
        enter("5");
        assertEquals("5", engine.getDisplay());
        assertEquals(CalculatorState.ENTERING_NUMBER, engine.getState());
    }

    @Test
    void decimalResultsHaveNoFloatingPointNoise() {
        assertEquals("0.3", compute("0.1", '+', "0.2").getDisplayText());
    }

    @Test
    void negativeResult() {
        assertEquals("-6", compute("2", '-', "8").getDisplayText());
    }

    @Test
    void largeIntegerResultDoesNotOverflowInt() {
        assertEquals("10000000000", compute("100000", '*', "100000").getDisplayText());
    }

    @Test
    void powerOperator() {
        assertEquals("1024", compute("2", '^', "10").getDisplayText());
    }

    @Test
    void sqrtOfPerfectSquare() {
        enter("81");
        Result result = engine.pressSqrt();

        assertEquals("9", result.getDisplayText());
        assertEquals(CalculatorState.SHOWING_RESULT, engine.getState());
    }

    @Test
    void sqrtKeepsPendingOperation() {
        enter("5");
        engine.pressOperator('+');
        enter("9");
        engine.pressSqrt();
        assertEquals("8", engine.pressEquals().getDisplayText());
    }

    @Test
    void lnOfOneIsZero() {
        enter("1");
        assertEquals("0", engine.pressLn().getDisplayText());
    }

    @Test
    void lnOfTen() {
        enter("10");
        assertEquals("2.30258509299405", engine.pressLn().getDisplayText());
    }

    @Test
    void unaryOperationsWhileOperatorPendingAreIgnored() {
        enter("9");
        engine.pressOperator('+');

        assertEquals("9", engine.pressSqrt().getDisplayText());
        assertEquals("9", engine.pressLn().getDisplayText());
        assertEquals(CalculatorState.OPERATOR_PENDING, engine.getState());
    }

    @Test
    void backspaceRemovesLastCharacterAndFallsBackToZero() {
        enter("123");
        assertEquals("12", engine.pressBackspace().getDisplayText());
        engine.pressBackspace();
        assertEquals("0", engine.pressBackspace().getDisplayText());
    }

    @Test
    void backspaceDoesNotEditAResult() {
        compute("6", '*', "7");
        assertEquals("42", engine.pressBackspace().getDisplayText());
    }

    @Test
    void clearResetsEverything() {
        enter("5");
        engine.pressOperator('+');
        enter("7");
        engine.pressClear();
        enter("3");

        assertEquals("3", engine.pressEquals().getDisplayText());
    }

    @Test
    void divisionByZeroReturnsError() {
        Result result = compute("8", '/', "0");

        assertTrue(result.isError());
        assertEquals(ErrorCode.DIV_BY_ZERO, result.getErrorCode());
        assertEquals(ErrorCode.DIV_BY_ZERO.getDefaultMessage(), result.getDisplayText());
        assertEquals(CalculatorState.ERROR, engine.getState());
        assertEquals(ErrorCode.DIV_BY_ZERO.getDefaultMessage(), engine.getDisplay());
    }

    @Test
    void moduloByZeroReturnsError() {
        assertEquals(ErrorCode.DIV_BY_ZERO, compute("8", '%', "0").getErrorCode());
    }

    @Test
    void zeroToNegativePowerReturnsDivByZero() {
        assertEquals(ErrorCode.DIV_BY_ZERO, CalculatorEngine.calculate(0, -1, '^').getErrorCode());
    }

    @Test
    void negativeBaseWithFractionalPowerIsInvalidDomain() {
        assertEquals(ErrorCode.INVALID_DOMAIN, CalculatorEngine.calculate(-8, 0.5, '^').getErrorCode());
    }

    @Test
    void overflowReturnsError() {
        assertEquals(ErrorCode.OVERFLOW, CalculatorEngine.calculate(1e308, 10, '*').getErrorCode());
        assertEquals(ErrorCode.OVERFLOW, CalculatorEngine.calculate(10, 1000, '^').getErrorCode());
    }

    @Test
    void sqrtOfNegativeNumberIsInvalidDomain() {
        engine.pressDigit(4);
        engine.pressOperator('-');
        enter("9");
        engine.pressEquals();

        Result result = engine.pressSqrt();

        assertEquals(ErrorCode.INVALID_DOMAIN, result.getErrorCode());
        assertEquals(CalculatorState.ERROR, engine.getState());
    }

    @Test
    void lnOfZeroIsInvalidDomain() {
        assertEquals(ErrorCode.INVALID_DOMAIN, engine.pressLn().getErrorCode());
    }

    @Test
    void lnOfNegativeNumberIsInvalidDomain() {
        compute("1", '-', "5");

        assertEquals(ErrorCode.INVALID_DOMAIN, engine.pressLn().getErrorCode());
    }

    @Test
    void commandsAreIgnoredInErrorStateUntilRecovery() {
        compute("8", '/', "0");
        String message = ErrorCode.DIV_BY_ZERO.getDefaultMessage();

        assertEquals(message, engine.pressOperator('+').getDisplayText());
        assertEquals(message, engine.pressEquals().getDisplayText());
        assertEquals(message, engine.pressSqrt().getDisplayText());
        assertEquals(message, engine.pressLn().getDisplayText());
        assertEquals(message, engine.pressBackspace().getDisplayText());
        assertEquals(CalculatorState.ERROR, engine.getState());
    }

    @Test
    void clearRecoversFromError() {
        compute("8", '/', "0");

        Result result = engine.pressClear();

        assertTrue(result.isSuccess());
        assertEquals("0", result.getDisplayText());
        assertEquals("6", compute("3", '*', "2").getDisplayText());
    }

    @Test
    void digitRecoversFromErrorAndStartsFreshEntry() {
        compute("8", '/', "0");

        assertEquals("5", engine.pressDigit(5).getDisplayText());
        assertEquals(CalculatorState.ENTERING_NUMBER, engine.getState());
        engine.pressOperator('+');
        enter("1");
        assertEquals("6", engine.pressEquals().getDisplayText());
    }

    @Test
    void pointRecoversFromError() {
        compute("8", '/', "0");

        assertEquals("0.", engine.pressPoint().getDisplayText());
    }

    @Test
    void successResultHasNoErrorCode() {
        assertNull(compute("1", '+', "1").getErrorCode());
    }
}
