package com.mybudget.widget;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.math.BigDecimal;

public class MainActivity extends Activity {
    private Budget b;
    private LinearLayout page;

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = new Budget(this);
    }

    @Override protected void onResume() {
        super.onResume();
        draw();
    }

    private void draw() {
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        page.setPadding(pad, pad, pad, pad);
        text(b.money(b.left()), 44);
        text("left of " + b.money(b.limit()) + "\nToday you can spend " + b.money(b.today()), 18);
        for (int i = 0; i < 3; i++) {
            final int n = i;
            button("Add " + Budget.NAMES[i] + "  " + b.money(b.price(i)), x -> { b.add(n); changed(); });
        }
        text(b.recent(), 16);
        button("Undo last tap", x -> { b.undo(); changed(); });
        button("Currency: " + b.cur() + " (tap to switch)", x -> { b.setCur(b.cur().equals("INR") ? "OMR" : "INR"); changed(); });
        final EditText limit = field("Monthly budget", b.limit());
        final EditText[] prices = new EditText[3];
        for (int i = 0; i < 3; i++) prices[i] = field(Budget.NAMES[i] + " price", b.price(i));
        button("Save budget and prices", x -> {
            try {
                long[] p = new long[3];
                for (int i = 0; i < 3; i++) p[i] = read(prices[i]);
                b.save(read(limit), p);
                changed();
            } catch (RuntimeException e) {
                Toast.makeText(this, "Enter amounts above zero", Toast.LENGTH_SHORT).show();
            }
        });
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.addView(page);
        setContentView(scroll);
    }

    private void changed() { BudgetWidget.refresh(this); draw(); }
    private void text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        page.addView(t);
    }
    private void button(String s, View.OnClickListener l) {
        Button x = new Button(this);
        x.setText(s);
        x.setOnClickListener(l);
        page.addView(x);
    }
    private EditText field(String label, long value) {
        text(label, 14);
        EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setText(BigDecimal.valueOf(value, 3).stripTrailingZeros().toPlainString());
        page.addView(e);
        return e;
    }
    private long read(EditText e) {
        long v = new BigDecimal(e.getText().toString().trim()).movePointRight(3).longValue();
        if (v <= 0) throw new IllegalArgumentException();
        return v;
    }
}
