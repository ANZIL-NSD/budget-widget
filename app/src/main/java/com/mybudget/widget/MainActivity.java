package com.mybudget.widget;

import android.app.Activity;
import android.graphics.Typeface;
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
        b = new Budget(this);
        setTheme(b.dark(this) ? android.R.style.Theme_DeviceDefault_NoActionBar : android.R.style.Theme_DeviceDefault_Light_NoActionBar);
        super.onCreate(s);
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
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(b.hero());
        card.setPadding(pad, pad, pad, pad);
        card.setElevation(pad / 2f);
        String[] lines = {"ANZIL BUDGET", b.money(b.left()), "left of " + b.money(b.limit()) + " · " + b.percent() + "% used", "Today you can spend " + b.money(b.today())};
        float[] sizes = {13, 42, 15, 18};
        for (int i = 0; i < lines.length; i++) {
            TextView t = new TextView(this);
            t.setText(lines[i]);
            t.setTextSize(sizes[i]);
            t.setTextColor(b.heroText());
            if (i != 2) t.setTypeface(Typeface.SERIF, Typeface.BOLD);
            card.addView(t);
        }
        page.addView(card);
        for (int i = 0; i < 3; i++) {
            final int n = i;
            button("Add " + Budget.NAMES[i] + "  " + b.money(b.price(i)), new int[]{R.drawable.btn_chai, R.drawable.btn_petrol, R.drawable.btn_food}[i], x -> { b.add(n); changed(); });
        }
        text(b.recent(), 16);
        button("Undo last tap", R.drawable.btn_plain, x -> { b.undo(); changed(); });
        button("Currency: " + b.cur() + " (tap to switch)", R.drawable.btn_plain, x -> { b.setCur(b.cur().equals("INR") ? "OMR" : "INR"); changed(); });
        button("Theme: " + b.theme() + " (tap to change)", R.drawable.btn_plain, x -> { b.nextTheme(); BudgetWidget.refresh(this); recreate(); });
        final EditText limit = field("Monthly budget", b.limit());
        final EditText[] prices = new EditText[3];
        for (int i = 0; i < 3; i++) prices[i] = field(Budget.NAMES[i] + " price", b.price(i));
        button("Save budget and prices", R.drawable.btn_food, x -> {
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
        scroll.setBackgroundColor(b.theme().equals("Night") ? 0xFF000000 : b.dark(this) ? 0xFF141926 : 0xFFFBF7EC);
        setContentView(scroll);
    }

    private void changed() { BudgetWidget.refresh(this); draw(); }
    private void text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        page.addView(t);
    }
    private void button(String s, int look, View.OnClickListener l) {
        Button x = new Button(this);
        x.setText(s);
        x.setOnClickListener(l);
        x.setBackgroundResource(look);
        x.setTextColor(0xFFFFFFFF);
        x.setAllCaps(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = (int) (10 * getResources().getDisplayMetrics().density);
        page.addView(x, lp);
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
