package com.marcanike.calculadora;

import java.util.Locale;

/** Pruebas sin dependencias; las ejecuta build.sh. */
public final class CalculatorTest {
    private static int failures;

    public static void main(String[] args) {
        // Teclas (p = paréntesis, < = borrar) y resultado tras pulsar =.
        solves("0.1+0.2", "0.3");
        solves("2+3*4", "14");
        solves("8/4/2", "1");
        solves("10-3-2", "5");
        solves("1/3*3", "1");
        solves("2*-3", "-6");
        solves("-5+2", "-3");
        solves("p2+3p*4", "20");
        solves("2p3+4", "14");
        solves("p1+2p3", "9");
        solves("50%", "0.5");
        solves("200+10%", "220");
        solves("200-10%", "180");
        solves("200*10%", "20");
        solves("200+10%*2", "200.2");
        solves("200+p10%p", "200.1");
        solves("999999999999999*999999999999999", "9.99999999999998E29");
        solves("1/3", "0.333333333333333");
        solves("1/1000000000000", "1E-12");
        solves("999999999999999+1", "1E15");
        solves("0*5", "0");

        types("5+*3", "5*3");
        types("5*-+3", "5+3");
        types("+5", "5");
        types("007", "7");
        types("1.2.3", "1.23");
        types(".5", "0.5");
        types("5%%", "5%");
        types("p-+", "(");
        types("12<", "1");
        types("<", "");
        types("1234567890123456", "123456789012345");

        fails("5/0");
        fails("0/0");
        fails("5/p3-3");

        Calculator calculator = typed("2+3");
        equal("2+3", calculator.solve());
        calculator.press('*');
        equal("5*", calculator.expression());
        calculator.solve();
        calculator = typed("2+3");
        calculator.solve();
        equal(null, calculator.solve());
        calculator.press('7');
        equal("7", calculator.expression());

        calculator = new Calculator("1E20", true);
        calculator.press('+');
        calculator.press('1');
        equal("1E20+1", calculator.expression());
        calculator = new Calculator("2*1E-20", false);
        calculator.backspace();
        equal("2*", calculator.expression());
        calculator = typed("8-");
        calculator.insert("-3");
        equal("8-(-3)", calculator.expression());
        equal("11", calculator.preview());
        calculator.insert("4");
        equal("4", calculator.expression());

        equal(null, typed("5").preview());
        equal(null, typed("5+").preview());
        equal(null, typed("5/0").preview());

        Formatter spanish = new Formatter(new Locale("es", "ES"));
        equal("1.234.567,8912\u2009×\u2009−2", spanish.format("1234567.8912*-2"));
        equal("1,5E−1234", spanish.format("1.5E-1234"));
        equal("999\u2009−\u2009(−1.000)", spanish.format("999-(-1000)"));
        equal("1,234.5", new Formatter(Locale.US).format("1234.5"));

        History history = new History();
        for (int i = 0; i < 60; i++) {
            history.add(i + "+0", String.valueOf(i));
        }
        History restored = History.parse(history.serialize());
        equal("50", String.valueOf(restored.entries.size()));
        equal("59+0", restored.entries.get(49).expression);
        equal("59", restored.entries.get(49).result);
        equal("0", String.valueOf(History.parse("").entries.size()));

        randomKeysNeverCrash();

        if (failures > 0) {
            System.out.println(failures + " pruebas fallidas");
            System.exit(1);
        }
        System.out.println("Pruebas correctas");
    }

    private static void randomKeysNeverCrash() {
        java.util.Random random = new java.util.Random(1);
        String keys = "0123456789.+-*/%p<=";
        for (int run = 0; run < 20000; run++) {
            Calculator calculator = new Calculator("", false);
            StringBuilder pressed = new StringBuilder();
            try {
                for (int i = 0; i < 40; i++) {
                    char key = keys.charAt(random.nextInt(keys.length()));
                    pressed.append(key);
                    if (key == '=') {
                        try {
                            calculator.solve();
                        } catch (ArithmeticException expected) {
                            // División entre cero.
                        }
                    } else {
                        press(calculator, key);
                    }
                    calculator.preview();
                }
            } catch (RuntimeException e) {
                failures++;
                System.out.println("Error con " + pressed + ": " + e);
                return;
            }
        }
    }

    private static Calculator typed(String keys) {
        Calculator calculator = new Calculator("", false);
        for (char key : keys.toCharArray()) {
            press(calculator, key);
        }
        return calculator;
    }

    private static void press(Calculator calculator, char key) {
        if (key == '<') {
            calculator.backspace();
        } else {
            calculator.press(key == 'p' ? '(' : key);
        }
    }

    private static void solves(String keys, String expected) {
        Calculator calculator = typed(keys);
        calculator.solve();
        equal(expected, calculator.expression());
    }

    private static void types(String keys, String expected) {
        equal(expected, typed(keys).expression());
    }

    private static void fails(String keys) {
        Calculator calculator = typed(keys);
        String before = calculator.expression();
        try {
            calculator.solve();
            equal("ArithmeticException", keys);
        } catch (ArithmeticException expected) {
            equal(before, calculator.expression());
        }
    }

    private static void equal(String expected, String actual) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            failures++;
            System.out.println("Esperaba " + expected + " y salió " + actual);
        }
    }
}
