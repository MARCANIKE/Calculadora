package com.marcanike.calculadora;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lo que el usuario va escribiendo. Cada pulsación deja siempre una expresión
 * que se puede seguir escribiendo; las que no tienen sentido se ignoran.
 */
final class Calculator {
    private static final int MAX_DIGITS = 15;
    private static final int MAX_LENGTH = 200;
    private static final Pattern LAST_NUMBER = Pattern.compile("\\d+(\\.\\d*)?(E-?\\d+)?$");
    private static final Pattern PLAIN_NUMBER = Pattern.compile("-?\\d+(\\.\\d*)?(E-?\\d+)?");

    private String expression;
    /** Tras pulsar =, el siguiente dígito empieza una cuenta nueva. */
    private boolean showingResult;

    Calculator(String expression, boolean showingResult) {
        this.expression = expression;
        this.showingResult = showingResult;
    }

    String expression() {
        return expression;
    }

    boolean showingResult() {
        return showingResult;
    }

    void press(char key) {
        if (expression.length() >= MAX_LENGTH) {
            return;
        }
        if (key >= '0' && key <= '9') {
            digit(key);
        } else if (key == '.') {
            point();
        } else if (key == '(') {
            parenthesis();
        } else if (key == '%') {
            if (endsWithOperand() && last() != '%') {
                expression += key;
            }
        } else {
            operator(key);
        }
        showingResult = false;
    }

    void backspace() {
        String number = lastNumber();
        // Un número como 1E20 se borra entero: "1E" no significa nada.
        int count = number.contains("E") ? number.length() : 1;
        expression = expression.substring(0, Math.max(0, expression.length() - count));
        showingResult = false;
    }

    void clear() {
        expression = "";
        showingResult = false;
    }

    /** Reutiliza un resultado del historial: completa la cuenta o empieza otra. */
    void insert(String value) {
        if (expression.isEmpty() || endsWithOperand()) {
            expression = value;
            showingResult = true;
        } else if (expression.length() + value.length() + 2 <= MAX_LENGTH) {
            expression += value.startsWith("-") ? "(" + value + ")" : value;
            showingResult = false;
        }
    }

    /** Resultado provisional, o null si aún no hay nada que calcular. */
    String preview() {
        try {
            String complete = completed();
            return isOperation(complete) ? toText(Evaluator.evaluate(complete)) : null;
        } catch (ArithmeticException e) {
            return null;
        }
    }

    /**
     * Resuelve la cuenta y deja el resultado como nueva expresión.
     *
     * @return la expresión resuelta, o null si no había nada que calcular
     * @throws ArithmeticException si no se puede calcular; la expresión no cambia
     */
    String solve() {
        String complete = completed();
        if (!isOperation(complete)) {
            return null;
        }
        expression = toText(Evaluator.evaluate(complete));
        showingResult = true;
        return complete;
    }

    static String toText(BigDecimal value) {
        BigDecimal rounded = value.round(new MathContext(MAX_DIGITS, RoundingMode.HALF_UP));
        if (rounded.signum() == 0) {
            return "0";
        }
        rounded = rounded.stripTrailingZeros();
        long exponent = (long) rounded.precision() - rounded.scale() - 1;
        if (exponent >= MAX_DIGITS || exponent < -9) {
            return rounded.scaleByPowerOfTen((int) -exponent).toPlainString() + "E" + exponent;
        }
        return rounded.toPlainString();
    }

    private void digit(char key) {
        if (showingResult) {
            expression = "";
        }
        String number = lastNumber();
        if (number.contains("E") || last() == ')' || last() == '%') {
            expression += "*" + key;
        } else if (number.equals("0")) {
            expression = expression.substring(0, expression.length() - 1) + key;
        } else if (number.replace(".", "").length() < MAX_DIGITS) {
            expression += key;
        }
    }

    private void point() {
        if (showingResult) {
            expression = "";
        }
        String number = lastNumber();
        if (number.contains("E") || last() == ')' || last() == '%') {
            expression += "*0.";
        } else if (number.isEmpty()) {
            expression += "0.";
        } else if (!number.contains(".")) {
            expression += ".";
        }
    }

    private void parenthesis() {
        if (!endsWithOperand()) {
            expression += "(";
        } else if (openParentheses(expression) > 0) {
            expression += ")";
        } else {
            expression += "*(";
        }
    }

    private void operator(char key) {
        boolean afterFactor = last() == '*' || last() == '/';
        if (key == '-' && (expression.isEmpty() || last() == '(' || afterFactor)) {
            expression += key;
            return;
        }
        while (isOperator(last())) {
            expression = expression.substring(0, expression.length() - 1);
        }
        if (endsWithOperand()) {
            expression += key;
        }
    }

    /** La expresión sin lo que quedó a medias y con los paréntesis cerrados. */
    private String completed() {
        int end = expression.length();
        while (end > 0 && (isOperator(expression.charAt(end - 1)) || expression.charAt(end - 1) == '(')) {
            end--;
        }
        StringBuilder complete = new StringBuilder(expression.substring(0, end));
        for (int i = openParentheses(complete.toString()); i > 0; i--) {
            complete.append(')');
        }
        return complete.toString();
    }

    private static boolean isOperation(String text) {
        return !text.isEmpty() && !PLAIN_NUMBER.matcher(text).matches();
    }

    private static int openParentheses(String text) {
        int open = 0;
        for (char c : text.toCharArray()) {
            open += c == '(' ? 1 : c == ')' ? -1 : 0;
        }
        return open;
    }

    private String lastNumber() {
        Matcher matcher = LAST_NUMBER.matcher(expression);
        return matcher.find() ? matcher.group() : "";
    }

    private boolean endsWithOperand() {
        return !expression.isEmpty() && last() != '(' && !isOperator(last());
    }

    private char last() {
        return expression.isEmpty() ? '\0' : expression.charAt(expression.length() - 1);
    }

    static boolean isOperator(char c) {
        return c == '+' || c == '-' || c == '*' || c == '/';
    }
}
