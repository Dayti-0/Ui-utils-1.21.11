package com.ui_utils.util;

import java.util.OptionalInt;

/**
 * Reads the numbers typed by the user, with the limits of the packet field they are for.
 */
public final class NumberInput {
    private NumberInput() {
    }

    /**
     * @return The number, or empty if the text is not a whole number between min and max
     */
    public static OptionalInt parse(String text, int min, int max) {
        try {
            int value = Integer.parseInt(text.trim());
            return value >= min && value <= max ? OptionalInt.of(value) : OptionalInt.empty();
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }
}
