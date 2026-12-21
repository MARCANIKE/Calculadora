package com.marcanike.calculadora;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.HorizontalScrollView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

// Sin lambdas: el compilador dx que usa build.sh no las admite.
public class MainActivity extends Activity {
    private static final String EXPRESSION = "expression";
    private static final String SHOWING_RESULT = "showingResult";
    private static final String HISTORY = "history";
    private static final float MAX_TEXT_SP = 60;
    private static final float MIN_TEXT_SP = 32;

    private Calculator calculator;
    private History history;
    private Formatter formatter;

    private HorizontalScrollView scroll;
    private TextView display;
    private TextView preview;
    private ListView historyList;
    private HistoryAdapter historyAdapter;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);

        SharedPreferences saved = getPreferences(MODE_PRIVATE);
        calculator = new Calculator(saved.getString(EXPRESSION, ""), saved.getBoolean(SHOWING_RESULT, false));
        history = History.parse(saved.getString(HISTORY, ""));
        formatter = new Formatter(Locale.getDefault());

        scroll = (HorizontalScrollView) findViewById(R.id.scroll);
        display = (TextView) findViewById(R.id.display);
        preview = (TextView) findViewById(R.id.preview);
        historyList = (ListView) findViewById(R.id.history);
        ((TextView) findViewById(R.id.point)).setText(String.valueOf(formatter.decimal));

        setUpKeys((ViewGroup) findViewById(R.id.keypad));
        setUpHistory();
        setUpCopy();

        scroll.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom,
                    int oldLeft, int oldTop, int oldRight, int oldBottom) {
                if (right - left != oldRight - oldLeft) {
                    v.post(new Runnable() {
                        @Override
                        public void run() {
                            fitDisplay();
                        }
                    });
                }
            }
        });
        refresh();
    }

    @Override
    protected void onPause() {
        super.onPause();
        getPreferences(MODE_PRIVATE).edit()
                .putString(EXPRESSION, calculator.expression())
                .putBoolean(SHOWING_RESULT, calculator.showingResult())
                .putString(HISTORY, history.serialize())
                .apply();
    }

    /** Teclado físico. */
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        char typed = (char) event.getUnicodeChar();
        if (keyCode == KeyEvent.KEYCODE_DEL) {
            press("backspace");
        } else if (keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) {
            press("=");
        } else if (typed == ',') {
            press(".");
        } else if (typed == ')') {
            press("(");
        } else if (typed != 0 && "0123456789.+-*/%(=".indexOf(typed) >= 0) {
            press(String.valueOf(typed));
        } else {
            return super.onKeyDown(keyCode, event);
        }
        return true;
    }

    /** Cada tecla lleva en android:tag lo que hace. */
    private void setUpKeys(ViewGroup group) {
        View.OnClickListener onClick = new View.OnClickListener() {
            @Override
            public void onClick(View key) {
                key.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                press((String) key.getTag());
            }
        };
        for (int row = 0; row < group.getChildCount(); row++) {
            ViewGroup keys = (ViewGroup) group.getChildAt(row);
            for (int i = 0; i < keys.getChildCount(); i++) {
                keys.getChildAt(i).setOnClickListener(onClick);
            }
        }
        findViewById(R.id.backspace).setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                press("clear");
                return true;
            }
        });
        findViewById(R.id.clear).setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                calculator.clear();
                history.entries.clear();
                historyAdapter.notifyDataSetChanged();
                refresh();
                toast(R.string.history_cleared);
                return true;
            }
        });
    }

    private void setUpHistory() {
        historyAdapter = new HistoryAdapter();
        historyList.setAdapter(historyAdapter);
        historyList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                calculator.insert(history.entries.get(position).result);
                refresh();
            }
        });
    }

    private void setUpCopy() {
        display.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                String result = calculator.preview();
                String text = formatter.format(result != null ? result : calculator.expression());
                if (text.isEmpty()) {
                    return false;
                }
                ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), text));
                // Desde Android 13 el propio sistema avisa de que se ha copiado.
                if (Build.VERSION.SDK_INT < 33) {
                    toast(R.string.copied);
                }
                return true;
            }
        });
    }

    private void press(String key) {
        switch (key) {
            case "clear":
                calculator.clear();
                break;
            case "backspace":
                calculator.backspace();
                break;
            case "=":
                solve();
                return;
            default:
                calculator.press(key.charAt(0));
        }
        refresh();
    }

    private void solve() {
        try {
            String solved = calculator.solve();
            if (solved != null) {
                history.add(solved, calculator.expression());
                historyAdapter.notifyDataSetChanged();
                historyList.setSelection(history.entries.size() - 1);
            }
            refresh();
        } catch (ArithmeticException e) {
            preview.setText(R.string.error);
        }
    }

    private void refresh() {
        String expression = calculator.expression();
        display.setText(expression.isEmpty() ? "0" : formatter.format(expression));
        String result = calculator.preview();
        preview.setText(result == null ? "" : formatter.format(result));
        fitDisplay();
    }

    /** Encoge el texto hasta que quepa; si ni así cabe, se desplaza y muestra el final. */
    private void fitDisplay() {
        int available = scroll.getWidth() - display.getPaddingLeft() - display.getPaddingRight();
        if (available <= 0) {
            return;
        }
        TextPaint paint = new TextPaint(display.getPaint());
        float max = sp(MAX_TEXT_SP);
        paint.setTextSize(max);
        float width = paint.measureText(display.getText().toString());
        float size = width <= available ? max : Math.max(sp(MIN_TEXT_SP), max * available / width * 0.98f);
        display.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        scroll.post(new Runnable() {
            @Override
            public void run() {
                scroll.scrollTo(display.getWidth(), 0);
            }
        });
    }

    private float sp(float value) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, getResources().getDisplayMetrics());
    }

    private void toast(int message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private final class HistoryAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return history.entries.size();
        }

        @Override
        public Object getItem(int position) {
            return history.entries.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View reused, ViewGroup parent) {
            TextView row = (TextView) (reused != null ? reused
                    : getLayoutInflater().inflate(R.layout.history_row, parent, false));
            History.Entry entry = history.entries.get(position);
            row.setText(formatter.format(entry.expression) + " = " + formatter.format(entry.result));
            return row;
        }
    }
}
