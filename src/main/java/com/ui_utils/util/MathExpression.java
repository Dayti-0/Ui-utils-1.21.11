package com.ui_utils.util;

/**
 * Small calculator behind the "math" command: + - * / ^ and parentheses.
 */
public final class MathExpression {
    private final String text;
    private int pos = 0;

    private MathExpression(String text) {
        this.text = text;
    }

    /**
     * @param expression The expression to calculate, spaces allowed
     * @return The result
     * @throws IllegalArgumentException If any part of the expression is not understood
     */
    public static double evaluate(String expression) {
        MathExpression parser = new MathExpression(expression.replaceAll("\\s+", ""));
        double result = parser.sum();
        if (parser.pos < parser.text.length()) {
            throw new IllegalArgumentException("Unexpected '" + parser.text.charAt(parser.pos) + "'");
        }
        return result;
    }

    private double sum() {
        double result = product();
        while (true) {
            if (skip('+')) result += product();
            else if (skip('-')) result -= product();
            else return result;
        }
    }

    private double product() {
        double result = signed();
        while (true) {
            if (skip('*')) result *= signed();
            else if (skip('/')) result /= signed();
            else return result;
        }
    }

    // The sign applies after the power: -2^2 is -4
    private double signed() {
        if (skip('-')) return -signed();
        if (skip('+')) return signed();
        return power();
    }

    private double power() {
        double base = primary();
        return skip('^') ? Math.pow(base, signed()) : base;
    }

    private double primary() {
        if (skip('(')) {
            double result = sum();
            if (!skip(')')) throw new IllegalArgumentException("Missing ')'");
            return result;
        }
        int start = pos;
        while (pos < text.length() && (isDigit(text.charAt(pos)) || text.charAt(pos) == '.')) {
            pos++;
        }
        return Double.parseDouble(text.substring(start, pos));
    }

    private boolean skip(char expected) {
        if (pos < text.length() && text.charAt(pos) == expected) {
            pos++;
            return true;
        }
        return false;
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }
}
