package com.ui_utils.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MathExpressionTest {
    @ParameterizedTest
    @CsvSource({
            "2+2*3, 8",
            "(2+2)*3, 12",
            "10-4-3, 3",
            "100/10/2, 5",
            "2^3^2, 512",
            "2^-1, 0.5",
            "-2^2, -4",
            "(-2)^2, 4",
            "--3, 3",
            "+5, 5",
            "2*-3, -6",
            "' 1 + 1 ', 2",
            ".5*4, 2",
    })
    void calculates(String expression, double expected) {
        assertEquals(expected, MathExpression.evaluate(expression), 1e-9);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "2+", "2 apples", "2(3)", "(2", "2)", "1.2.3", "a", "2,5", "^2"})
    void refusesWhatItDoesNotUnderstand(String expression) {
        assertThrows(IllegalArgumentException.class, () -> MathExpression.evaluate(expression));
    }

    @Test
    void longestChatMessageDoesNotOverflowTheStack() {
        assertThrows(IllegalArgumentException.class, () -> MathExpression.evaluate("(".repeat(256)));
    }
}
