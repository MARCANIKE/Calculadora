package com.marcanike.calculadora;

import java.math.BigDecimal;
import java.math.MathContext;

/**
 * Evalúa expresiones con + - * / % y paréntesis usando aritmética decimal,
 * así que 0.1+0.2 es exactamente 0.3. Lanza ArithmeticException si se divide
 * entre cero o el número se desborda, e IllegalArgumentException si la
 * expresión está mal formada.
 */
final class Evaluator {
    private static final MathContext PRECISION = MathContext.DECIMAL128;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final String text;
    private int pos;
    /** Si el último término leído es un porcentaje simple, como el 10% de 200+10%. */
    private boolean percentTerm;

    private Evaluator(String text) {
        this.text = text;
    }

    static BigDecimal evaluate(String expression) {
        Evaluator evaluator = new Evaluator(expression);
        BigDecimal value = evaluator.sum();
        if (evaluator.pos != expression.length()) {
            throw new IllegalArgumentException(expression);
        }
        return value;
    }

    private BigDecimal sum() {
        BigDecimal left = product();
        while (peek() == '+' || peek() == '-') {
            char operator = text.charAt(pos++);
            BigDecimal right = product();
            if (percentTerm) {
                // 200+10% suma el 10% de 200, como en cualquier calculadora de móvil.
                right = left.multiply(right, PRECISION);
            }
            left = operator == '+' ? left.add(right, PRECISION) : left.subtract(right, PRECISION);
        }
        percentTerm = false;
        return left;
    }

    private BigDecimal product() {
        BigDecimal left = factor();
        while (peek() == '*' || peek() == '/') {
            char operator = text.charAt(pos++);
            BigDecimal right = factor();
            left = operator == '*' ? left.multiply(right, PRECISION) : left.divide(right, PRECISION);
            percentTerm = false;
        }
        return left;
    }

    private BigDecimal factor() {
        if (peek() == '-') {
            pos++;
            return factor().negate();
        }
        BigDecimal value;
        if (peek() == '(') {
            pos++;
            value = sum();
            if (peek() != ')') {
                throw new IllegalArgumentException(text);
            }
            pos++;
        } else {
            value = number();
        }
        percentTerm = peek() == '%';
        if (percentTerm) {
            pos++;
            value = value.divide(HUNDRED, PRECISION);
        }
        return value;
    }

    private BigDecimal number() {
        int start = pos;
        while (Character.isDigit(peek()) || peek() == '.') {
            pos++;
        }
        if (peek() == 'E') {
            pos++;
            if (peek() == '-') {
                pos++;
            }
            while (Character.isDigit(peek())) {
                pos++;
            }
        }
        // NumberFormatException es una IllegalArgumentException.
        return new BigDecimal(text.substring(start, pos));
    }

    private char peek() {
        return pos < text.length() ? text.charAt(pos) : '\0';
    }
}
