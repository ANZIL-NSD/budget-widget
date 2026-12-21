package com.mybudget.widget;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.math.BigDecimal;

public class MainActivity extends Activity {
    private static final int GOLD = 0xFFF5D67B, CREAM = 0xFFFFF1C9;
    private Budget b;
    private ValueAnimator glow;

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = new Budget(this);
        if (getIntent().hasExtra("selftest")) {
            BudgetWidget.views(this).apply(this, new FrameLayout(this));
            Log.i("AnzoraTest", "widget ok");
        }
    }

    @Override protected void onResume() { super.onResume(); draw(); }
    @Override protected void onPause() { super.onPause(); if (glow != null) glow.cancel(); }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private void draw() {
        if (glow != null) glow.cancel();
        LinearLayout page = column();
        page.setPadding(dp(18), dp(20), dp(18), dp(32));

        TextView brand = text(page, "ANZORA", 30, GOLD);
        brand.setLetterSpacing(0.4f);
        brand.setGravity(Gravity.CENTER);
        TextView tag = text(page, "BUDGET PLANNER", 11, CREAM);
        tag.setLetterSpacing(0.45f);
        tag.setGravity(Gravity.CENTER);
        final TextView lights = text(page, "", 14, GOLD);
        lights.setGravity(Gravity.CENTER);

        LinearLayout hero = panel(page, b.hero());
        text(hero, "Money left this month", 13, CREAM);
        text(hero, b.money(b.left()), 42, CREAM);
        text(hero, "of " + b.money(b.limit()) + "  ·  " + b.percent() + "% used  ·  " + b.status(), 13, CREAM);
        android.widget.ProgressBar bar = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setProgressDrawable(getDrawable(R.drawable.progress));
        bar.setProgress(b.percent());
        hero.addView(bar, new LinearLayout.LayoutParams(-1, dp(10)));
        text(hero, "Today you can spend", 13, CREAM).setPadding(0, dp(12), 0, 0);
        text(hero, b.money(b.today()), 28, GOLD);

        // live lights: travelling sparkles and a breathing card
        final String[] frames = {"✦  ·  ·  ✦  ·  ·  ✦", "·  ✦  ·  ·  ✦  ·  ·", "·  ·  ✦  ·  ·  ✦  ·"};
        glow = ValueAnimator.ofFloat(0f, 3f);
        glow.setDuration(1800);
        glow.setRepeatCount(ValueAnimator.INFINITE);
        glow.setInterpolator(new android.view.animation.LinearInterpolator());
        glow.addUpdateListener(a -> {
            float t = (Float) a.getAnimatedValue();
            lights.setText(frames[(int) t % 3]);
            hero.setAlpha(0.93f + 0.07f * (float) Math.sin(t / 3f * 2 * Math.PI));
        });
        glow.start();

        LinearLayout row = new LinearLayout(this);
        for (int i = 0; i < 3; i++) {
            final int n = i;
            Button x = button(Budget.NAMES[i] + "\n" + b.money(b.price(i)), R.drawable.btn_ruby, CREAM, v -> { b.add(n); changed(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(68), 1);
            lp.setMargins(dp(3), dp(14), dp(3), 0);
            row.addView(x, lp);
        }
        page.addView(row);

        LinearLayout last = panel(page, R.drawable.box);
        heading(last, "LAST 3 EXPENSES");
        text(last, b.recent(), 15, CREAM).setLineSpacing(dp(6), 1f);
        add(last, button("Undo last tap", R.drawable.btn_plain, CREAM, v -> { b.undo(); changed(); }));
        add(last, button("Reset this month", R.drawable.btn_gold, 0xFF2A0A14, v -> new AlertDialog.Builder(this)
                .setTitle("Reset this month?")
                .setMessage("This clears this month's " + b.cur() + " expenses. Your budget and prices stay.")
                .setPositiveButton("Reset", (d, w) -> { b.reset(); changed(); })
                .setNegativeButton("Cancel", null)
                .show()));

        LinearLayout set = panel(page, R.drawable.box);
        heading(set, "SETTINGS");
        add(set, button("Currency: " + b.cur() + "  (tap to switch)", R.drawable.btn_plain, CREAM, v -> { b.setCur(b.cur().equals("INR") ? "OMR" : "INR"); changed(); }));
        add(set, button("Theme: " + b.theme() + "  (tap to change)", R.drawable.btn_plain, CREAM, v -> { b.nextTheme(); changed(); }));
        final EditText limit = field(set, "Monthly budget", b.limit());
        final EditText[] prices = new EditText[3];
        for (int i = 0; i < 3; i++) prices[i] = field(set, Budget.NAMES[i] + " price", b.price(i));
        add(set, button("Save", R.drawable.btn_gold, 0xFF2A0A14, v -> {
            try {
                long[] p = new long[3];
                for (int i = 0; i < 3; i++) p[i] = read(prices[i]);
                b.save(read(limit), p);
                changed();
            } catch (RuntimeException e) {
                Toast.makeText(this, "Enter amounts above zero", Toast.LENGTH_SHORT).show();
            }
        }));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(b.theme().equals("Noir") ? 0xFF000000 : 0xFF14040A);
        scroll.addView(page);
        int y = 0;
        View old = ((android.view.ViewGroup) findViewById(android.R.id.content)).getChildAt(0);
        if (old != null) y = old.getScrollY();
        setContentView(scroll);
        final int keep = y;
        scroll.post(() -> scroll.scrollTo(0, keep));
    }

    private void changed() { BudgetWidget.refresh(this); draw(); }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    private LinearLayout panel(LinearLayout page, int look) {
        LinearLayout l = column();
        l.setBackgroundResource(look);
        l.setPadding(dp(18), dp(16), dp(18), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(14);
        page.addView(l, lp);
        return l;
    }
    private TextView text(LinearLayout into, String s, int size, int colour) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(colour);
        if (size >= 28) t.setTypeface(Typeface.SERIF, Typeface.BOLD);
        into.addView(t);
        return t;
    }
    private void heading(LinearLayout into, String s) {
        text(into, s, 12, GOLD).setLetterSpacing(0.2f);
    }
    private Button button(String s, int look, int colour, View.OnClickListener l) {
        Button x = new Button(this);
        x.setText(s);
        x.setAllCaps(false);
        x.setTextColor(colour);
        x.setBackgroundResource(look);
        x.setOnClickListener(l);
        return x;
    }
    private void add(LinearLayout into, View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(56));
        lp.topMargin = dp(10);
        into.addView(v, lp);
    }
    private EditText field(LinearLayout into, String label, long value) {
        text(into, label, 13, GOLD).setPadding(0, dp(12), 0, 0);
        EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setTextColor(CREAM);
        e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(GOLD));
        e.setText(BigDecimal.valueOf(value, 3).stripTrailingZeros().toPlainString());
        into.addView(e);
        return e;
    }
    private long read(EditText e) {
        long v = new BigDecimal(e.getText().toString().trim()).movePointRight(3).longValue();
        if (v <= 0) throw new IllegalArgumentException();
        return v;
    }
}
