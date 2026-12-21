package com.marcanike.calculadora;

import java.util.ArrayList;
import java.util.List;

/** Últimas cuentas resueltas, de la más antigua a la más reciente. */
final class History {
    private static final int MAX_ENTRIES = 50;

    static final class Entry {
        final String expression;
        final String result;

        Entry(String expression, String result) {
            this.expression = expression;
            this.result = result;
        }
    }

    final List<Entry> entries = new ArrayList<>();

    /** Una cuenta por línea, con la forma expresión=resultado. */
    static History parse(String saved) {
        History history = new History();
        for (String line : saved.split("\n")) {
            int equals = line.indexOf('=');
            if (equals > 0) {
                history.add(line.substring(0, equals), line.substring(equals + 1));
            }
        }
        return history;
    }

    void add(String expression, String result) {
        entries.add(new Entry(expression, result));
        if (entries.size() > MAX_ENTRIES) {
            entries.remove(0);
        }
    }

    String serialize() {
        StringBuilder out = new StringBuilder();
        for (Entry entry : entries) {
            out.append(entry.expression).append('=').append(entry.result).append('\n');
        }
        return out.toString();
    }
}
