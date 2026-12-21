package com.marcanike.calculadora;

import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Pasa una expresión interna (1234.5*2) a como se lee en pantalla (1.234,5 × 2). */
final class Formatter {
    private static final char THIN_SPACE = '\u2009';

    final char decimal;
    private final char grouping;

    Formatter(Locale locale) {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(locale);
        decimal = symbols.getDecimalSeparator();
        grouping = symbols.getGroupingSeparator();
    }

    String format(String expression) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < expression.length()) {
            char c = expression.charAt(i);
            if (Character.isDigit(c)) {
                int end = i;
                while (end < expression.length() && Character.isDigit(expression.charAt(end))) {
                    end++;
                }
                boolean integerPart = i == 0
                        || (expression.charAt(i - 1) != '.' && !isExponent(expression, i));
                for (int d = i; d < end; d++) {
                    if (integerPart && d > i && (end - d) % 3 == 0) {
                        out.append(grouping);
                    }
                    out.append(expression.charAt(d));
                }
                i = end;
                continue;
            }
            if (Calculator.isOperator(c)) {
                char previous = i == 0 ? '(' : expression.charAt(i - 1);
                boolean unary = previous == '(' || previous == 'E' || Calculator.isOperator(previous);
                if (unary) {
                    out.append(symbol(c));
                } else {
                    out.append(THIN_SPACE).append(symbol(c)).append(THIN_SPACE);
                }
            } else {
                out.append(c == '.' ? decimal : c);
            }
            i++;
        }
        return out.toString();
    }

    private static boolean isExponent(String text, int digit) {
        return text.charAt(digit - 1) == 'E'
                || (digit > 1 && text.charAt(digit - 1) == '-' && text.charAt(digit - 2) == 'E');
    }

    private static char symbol(char operator) {
        switch (operator) {
            case '*': return '×';
            case '/': return '÷';
            case '-': return '−';
            default: return operator;
        }
    }
}
