package com.ui_utils.util;

import org.junit.jupiter.api.Test;

import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NumberInputTest {
    @Test
    void readsNumbersWithinTheLimits() {
        assertEquals(OptionalInt.of(5), NumberInput.parse(" 5 ", 0, 10));
        assertEquals(OptionalInt.of(-999), NumberInput.parse("-999", Short.MIN_VALUE, Short.MAX_VALUE));
    }

    @Test
    void refusesTheRest() {
        assertEquals(OptionalInt.empty(), NumberInput.parse("", 0, 10));
        assertEquals(OptionalInt.empty(), NumberInput.parse("abc", 0, 10));
        assertEquals(OptionalInt.empty(), NumberInput.parse("11", 0, 10));
        assertEquals(OptionalInt.empty(), NumberInput.parse("40000", Short.MIN_VALUE, Short.MAX_VALUE));
        assertEquals(OptionalInt.empty(), NumberInput.parse("99999999999", 0, Integer.MAX_VALUE));
    }
}
