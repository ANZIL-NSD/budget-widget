package com.mybudget.widget;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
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
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.math.BigDecimal;

public class MainActivity extends Activity {
    private int GOLD, CREAM, part;
    private Look k;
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
        k = new Look(this);
        GOLD = k.colour(3);
        CREAM = k.colour(4);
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

        LinearLayout hero = panel(page, k.card(b.level()));
        final int ink = k.cardText(b.level());
        text(hero, "Money left this month", 13, ink);
        text(hero, b.money(b.left()), 42, ink);
        text(hero, "of " + b.money(b.limit()) + "  ·  " + b.percent() + "% used  ·  " + b.status(), 13, ink);
        android.widget.ProgressBar bar = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setProgressDrawable(getDrawable(R.drawable.progress).mutate());
        bar.setProgress(b.percent());
        hero.addView(bar, new LinearLayout.LayoutParams(-1, dp(10)));
        text(hero, "Today you can spend", 13, ink).setPadding(0, dp(12), 0, 0);
        text(hero, b.money(b.today()), 28, GOLD);

        // live lights: travelling sparkles and a breathing card
        final String[] frames = {"✦  ·  ·  ✦  ·  ·  ✦", "·  ✦  ·  ·  ✦  ·  ·", "·  ·  ✦  ·  ·  ✦  ·"};
        lights.setVisibility(k.lights() ? View.VISIBLE : View.GONE);
        if (k.lights()) {
            glow = ValueAnimator.ofFloat(0f, 3f);
            glow.setDuration(3300 - k.speed() * 300);
            glow.setRepeatCount(ValueAnimator.INFINITE);
            glow.setInterpolator(new android.view.animation.LinearInterpolator());
            glow.addUpdateListener(a -> {
                float t = (Float) a.getAnimatedValue();
                lights.setText(frames[(int) t % 3]);
                if (k.rainbow()) lights.setTextColor(Color.HSVToColor(new float[]{t * 120 % 360, 0.7f, 1f}));
                hero.setAlpha(0.9f + 0.1f * (float) Math.sin(t / 3f * 2 * Math.PI));
            });
            glow.start();
        }

        LinearLayout row = new LinearLayout(this);
        for (int i = 0; i < 3; i++) {
            final int n = i;
            Button x = button(Budget.NAMES[i] + "\n" + b.money(b.price(i)), 0, CREAM, v -> { b.add(n); changed(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(68 * k.text() / 100), 1);
            lp.setMargins(dp(3), dp(14), dp(3), 0);
            row.addView(x, lp);
        }
        page.addView(row);

        LinearLayout last = panel(page, k.colour(0) == 0 ? 0 : Look.shade(k.colour(1), 2.2f));
        heading(last, "LAST 3 EXPENSES");
        text(last, b.recent(), 15, CREAM).setLineSpacing(dp(6), 1f);
        add(last, button("Undo last tap", 0, CREAM, v -> { b.undo(); changed(); }));
        add(last, button("Reset this month", 1, 0xFF241705, v -> new AlertDialog.Builder(this)
                .setTitle("Reset this month?")
                .setMessage("This clears this month's " + b.cur() + " expenses. Your budget and prices stay.")
                .setPositiveButton("Reset", (d, w) -> { b.reset(); changed(); })
                .setNegativeButton("Cancel", null)
                .show()));

        LinearLayout set = panel(page, k.colour(0) == 0 ? 0 : Look.shade(k.colour(1), 2.2f));
        heading(set, "SETTINGS");
        add(set, button("Currency: " + b.cur() + "  (tap to switch)", 0, CREAM, v -> { b.setCur(b.cur().equals("INR") ? "OMR" : "INR"); changed(); }));
        final EditText limit = field(set, "Monthly budget", b.limit());
        final EditText[] prices = new EditText[3];
        for (int i = 0; i < 3; i++) prices[i] = field(set, Budget.NAMES[i] + " price", b.price(i));
        add(set, button("Save", 1, 0xFF241705, v -> {
            try {
                long[] p = new long[3];
                for (int i = 0; i < 3; i++) p[i] = read(prices[i]);
                b.save(read(limit), p);
                changed();
            } catch (RuntimeException e) {
                Toast.makeText(this, "Enter amounts above zero", Toast.LENGTH_SHORT).show();
            }
        }));

        LinearLayout style = panel(page, Look.shade(k.colour(1), 2.2f));
        heading(style, "APPEARANCE");
        for (int i = 0; i < Look.PRESETS.length; i++) {
            final int n = i;
            add(style, button(Look.PRESETS[i] + " style", 0, CREAM, v -> { k.preset(n); changed(); }));
        }
        add(style, button("Colour of: " + Look.PARTS[part] + "  (tap to choose)", 1, 0xFF241705, v -> new AlertDialog.Builder(this)
                .setItems(Look.PARTS, (d, n) -> { part = n; draw(); }).show()));
        final View swatch = new View(this);
        swatch.setBackground(Look.box(k.colour(part), GOLD, dp(14)));
        add(style, swatch);
        final int[] shift = {16, 8, 0};
        for (int i = 0; i < 3; i++) {
            final int n = i;
            slider(style, new String[]{"Red", "Green", "Blue"}[i], (k.colour(part) >> shift[i]) & 255, 0, 255, value -> {
                int c = (k.colour(part) & ~(255 << shift[n])) | (value << shift[n]);
                k.colour(part, c);
                swatch.setBackground(Look.box(c, GOLD, dp(14)));
            });
        }
        slider(style, "Text size %", k.text(), 80, 140, k::text);
        slider(style, "Light speed", k.speed(), 1, 10, k::speed);
        add(style, button("Lights: " + (k.lights() ? "On" : "Off"), 0, CREAM, v -> { k.flip("lights", k.lights()); changed(); }));
        add(style, button("RGB rainbow lights: " + (k.rainbow() ? "On" : "Off"), 0, CREAM, v -> { k.flip("rainbow", k.rainbow()); changed(); }));
        add(style, button("Restore original look", 0, CREAM, v -> { k.reset(); changed(); }));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(k.colour(1));
        scroll.addView(page);
        int y = 0;
        View old = ((android.view.ViewGroup) findViewById(android.R.id.content)).getChildAt(0);
        if (old != null) y = old.getScrollY();
        setContentView(scroll);
        final int keep = y;
        scroll.post(() -> scroll.scrollTo(0, keep));
    }

    private interface Pick { void set(int value); }

    /** Saves while dragging and redraws the app and widget when the finger lifts. */
    private void slider(LinearLayout into, String label, int value, int min, int max, Pick pick) {
        final TextView t = text(into, label + ": " + value, 13, GOLD);
        t.setPadding(0, dp(12), 0, 0);
        SeekBar bar = new SeekBar(this);
        bar.setMin(min);
        bar.setMax(max);
        bar.setProgress(value);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar x, int v, boolean user) { if (user) { t.setText(label + ": " + v); pick.set(v); } }
            public void onStartTrackingTouch(SeekBar x) { }
            public void onStopTrackingTouch(SeekBar x) { changed(); }
        });
        into.addView(bar, new LinearLayout.LayoutParams(-1, dp(44)));
    }

    private void changed() { BudgetWidget.refresh(this); draw(); }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    private LinearLayout panel(LinearLayout page, int colour) {
        LinearLayout l = column();
        l.setBackground(Look.box(colour, GOLD, dp(22)));
        l.setPadding(dp(18), dp(16), dp(18), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(14);
        page.addView(l, lp);
        return l;
    }
    private TextView text(LinearLayout into, String s, int size, int colour) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size * k.text() / 100f);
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
        x.setTextSize(14 * k.text() / 100f);
        x.setBackground(Look.button(look == 1 ? GOLD : k.colour(2), GOLD, getResources().getDisplayMetrics().density));
        x.setOnClickListener(l);
        return x;
    }
    private void add(LinearLayout into, View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(56 * k.text() / 100));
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
