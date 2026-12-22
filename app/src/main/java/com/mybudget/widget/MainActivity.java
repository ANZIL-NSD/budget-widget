package com.mybudget.widget;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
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
    private static final String[] APPS = {"com.instagram.android", "com.google.android.youtube", "com.github.android"};
    private static final String[] LINKS = {
        "https://www.instagram.com/anziil.zyn?lqvp=Y29zZThxc2dwd3do",
        "https://youtube.com/@webwizard17?si=62nkmHEmDq9vZcW4",
        "https://github.com/ANZIL-NSD"};
    private int GOLD, CREAM, part;
    private Look k;
    private Budget b;
    private ValueAnimator glow;
    private final java.util.List<android.animation.Animator> alive = new java.util.ArrayList<>();
    private boolean open;
    private ScrollView mainScroll, menuScroll;
    private View shade;
    private boolean advanced, speechReady;
    private TextToSpeech voice;
    private AlertDialog chat;
    private TextView answer;

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        b = new Budget(this);
        open = getIntent().hasExtra("menu");
        if (getIntent().hasExtra("selftest")) {
            BudgetWidget.views(this).apply(this, new FrameLayout(this));
            Log.i("AnzoraTest", "widget ok");
        }
        voice = new TextToSpeech(this, status -> speechReady = status == TextToSpeech.SUCCESS);
    }

    @Override protected void onResume() { super.onResume(); draw(); }
    @Override protected void onPause() { super.onPause(); stop(); if (voice != null) voice.stop(); }
    @Override protected void onDestroy() {
        if (chat != null) chat.dismiss();
        if (voice != null) voice.shutdown();
        super.onDestroy();
    }
    @Override protected void onPostResume() {
        super.onPostResume();
        if (getIntent().hasExtra("pet")) { getIntent().removeExtra("pet"); talk(); }
    }
    @Override protected void onActivityResult(int code, int result, Intent data) {
        if (code != 7 || result != RESULT_OK || data == null) return;
        java.util.ArrayList<String> heard = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (heard != null && !heard.isEmpty()) { talk(); ask(heard.get(0)); }
    }
    @Override public void onBackPressed() { if (open) slide(false); else super.onBackPressed(); }

    private void stop() {
        if (glow != null) glow.cancel();
        for (android.animation.Animator a : alive) a.cancel();
        alive.clear();
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private void draw() {
        stop();
        k = new Look(this);
        GOLD = k.colour(3);
        CREAM = k.colour(4);
        LinearLayout page = column();
        page.setPadding(dp(18), dp(20), dp(18), dp(32));

        TextView dots = text(page, "⋮", 30, GOLD);
        dots.setGravity(Gravity.CENTER);
        dots.setContentDescription("Open menu");
        dots.setBackground(Look.button(k.colour(2), GOLD, getResources().getDisplayMetrics().density));
        LinearLayout top = new LinearLayout(this);
        page.removeView(dots);
        Pet pet = new Pet(this, GOLD, b.level());
        pet.setOnClickListener(v -> talk());
        top.addView(pet, new LinearLayout.LayoutParams(dp(58), dp(52)));
        pet.setVisibility(b.on("pet") ? View.VISIBLE : View.INVISIBLE);
        top.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        top.addView(dots, new LinearLayout.LayoutParams(dp(52), dp(52)));
        page.addView(top);
        dots.setOnClickListener(v -> slide(true));
        LinearLayout menu = column();
        menu.setPadding(dp(14), dp(20), dp(14), dp(32));
        TextView close = text(menu, "✕  Close menu", 15, GOLD);
        close.setPadding(dp(4), dp(8), dp(4), dp(8));
        close.setOnClickListener(v -> slide(false));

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
            Button x = button(b.name(i) + "\n" + b.money(b.price(i)), 0, CREAM, v -> { b.add(n); changed(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(68 * k.text() / 100), 1);
            lp.setMargins(dp(3), dp(14), dp(3), 0);
            row.addView(x, lp);
        }
        page.addView(row);

        LinearLayout last = panel(menu, k.colour(0) == 0 ? 0 : Look.shade(k.colour(1), 2.2f));
        heading(last, "LAST 3 EXPENSES");
        text(last, b.recent(), 15, CREAM).setLineSpacing(dp(6), 1f);
        LinearLayout actions = column();
        page.addView(actions);
        add(actions, button("Undo last tap", 0, CREAM, v -> { b.undo(); changed(); }));
        add(actions, button("Reset this month", 1, 0xFF241705, v -> new AlertDialog.Builder(this)
                .setTitle("Reset this month?")
                .setMessage("This clears this month's " + b.cur() + " expenses. Your budget and prices stay.")
                .setPositiveButton("Reset", (d, w) -> { b.reset(); changed(); })
                .setNegativeButton("Cancel", null)
                .show()));

        LinearLayout set = panel(menu, k.colour(0) == 0 ? 0 : Look.shade(k.colour(1), 2.2f));
        heading(set, "SETTINGS");
        add(set, button("Currency: " + b.cur() + "  (tap to switch)", 0, CREAM, v -> { b.setCur(b.cur().equals("INR") ? "OMR" : "INR"); changed(); }));
        final EditText limit = field(set, "Monthly budget", b.limit());
        final EditText[] prices = new EditText[3];
        for (int i = 0; i < 3; i++) prices[i] = field(set, b.name(i) + " price", b.price(i));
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

        LinearLayout style = panel(menu, Look.shade(k.colour(1), 2.2f));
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

        LinearLayout more = panel(menu, Look.shade(k.colour(1), 2.2f));
        add(more, button("Advanced settings " + (advanced ? "▲" : "▼"), 1, 0xFF241705, v -> { advanced = !advanced; draw(); }));
        if (advanced) advanced(more);

        // animated links at the foot of the main screen
        LinearLayout links = new LinearLayout(this);
        String[][] all = {{"Instagram", LINKS[0]}, {"YouTube", LINKS[1]}, {"GitHub", LINKS[2]}};
        int[] art = {R.drawable.ic_photo, R.drawable.ic_video, R.drawable.ic_code};
        for (int i = 0; i < 3; i++) {
            final String url = all[i][1];
            LinearLayout one = column();
            one.setGravity(Gravity.CENTER_HORIZONTAL);
            android.widget.ImageView icon = new android.widget.ImageView(this);
            try {
                icon.setImageDrawable(getPackageManager().getApplicationIcon(APPS[i]));
            } catch (android.content.pm.PackageManager.NameNotFoundException missing) {
                icon.setImageResource(art[i]);
                icon.setBackground(Look.box(k.colour(2), GOLD, dp(32)));
                icon.setPadding(dp(15), dp(15), dp(15), dp(15));
            }
            icon.setElevation(dp(6));
            one.addView(icon, new LinearLayout.LayoutParams(dp(62), dp(62)));
            text(one, all[i][0], 12, CREAM).setGravity(Gravity.CENTER);
            one.setContentDescription("Open my " + all[i][0]);
            one.setOnClickListener(v -> visit(url));
            links.addView(one, new LinearLayout.LayoutParams(0, -2, 1));
            beat(icon, "scaleX", i);
            beat(icon, "scaleY", i);
        }
        LinearLayout.LayoutParams foot = new LinearLayout.LayoutParams(-1, -2);
        foot.topMargin = dp(32);
        page.setClipChildren(false);
        links.setClipChildren(false);
        page.addView(links, foot);
        TextView legal = text(page, "© 2026 Anzora Creations. All rights reserved.", 13, GOLD);
        legal.setGravity(Gravity.CENTER);
        legal.setPadding(0, dp(20), 0, 0);

        int y = mainScroll == null ? 0 : mainScroll.getScrollY(), my = menuScroll == null ? 0 : menuScroll.getScrollY();
        mainScroll = new ScrollView(this);
        mainScroll.setFillViewport(true);
        mainScroll.addView(page);
        menuScroll = new ScrollView(this);
        menuScroll.setFillViewport(true);
        menuScroll.setBackgroundColor(k.colour(1));
        menuScroll.setElevation(dp(16));
        menuScroll.addView(menu);
        shade = new View(this);
        shade.setBackgroundColor(0xAA000000);
        shade.setOnClickListener(v -> slide(false));
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(k.colour(1));
        root.addView(mainScroll);
        root.addView(shade);
        int width = Math.min(dp(330), getResources().getDisplayMetrics().widthPixels * 86 / 100);
        root.addView(menuScroll, new FrameLayout.LayoutParams(width, -1, Gravity.END));
        menuScroll.setTranslationX(open ? 0 : width);
        menuScroll.setVisibility(open ? View.VISIBLE : View.INVISIBLE);
        shade.setVisibility(open ? View.VISIBLE : View.GONE);
        setContentView(root);
        final ScrollView one = mainScroll, two = menuScroll;
        one.post(() -> { one.scrollTo(0, y); two.scrollTo(0, my); });
    }

    private void slide(boolean show) {
        open = show;
        final ScrollView m = menuScroll;
        final View dim = shade;
        float width = m.getLayoutParams().width;
        m.setVisibility(View.VISIBLE);
        dim.setVisibility(show ? View.VISIBLE : View.GONE);
        m.animate().translationX(show ? 0 : width).setDuration(260)
            .withEndAction(() -> { if (!show) m.setVisibility(View.INVISIBLE); }).start();
    }

    private void beat(View v, String property, int order) {
        android.animation.ObjectAnimator a = android.animation.ObjectAnimator.ofFloat(v, property, 1f, 1.12f);
        a.setDuration(800);
        a.setStartDelay(order * 260);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.setRepeatMode(ValueAnimator.REVERSE);
        a.start();
        alive.add(a);
    }

    private void visit(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, "No app can open this link", Toast.LENGTH_SHORT).show();
        }
    }

    private EditText words(LinearLayout into, String label, String value) {
        text(into, label, 13, GOLD).setPadding(0, dp(12), 0, 0);
        EditText e = new EditText(this);
        e.setSingleLine();
        e.setTextColor(CREAM);
        e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(GOLD));
        e.setText(value);
        into.addView(e);
        return e;
    }

    private void advanced(LinearLayout into) {
        heading(into, "ADD ANY EXPENSE");
        final EditText what = words(into, "What was it?", "");
        final EditText much = words(into, "Amount", "");
        much.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        add(into, button("Add expense", 0, CREAM, v -> {
            try { b.add(what.getText().toString(), read(much)); changed(); }
            catch (RuntimeException e) { Toast.makeText(this, "Enter an amount above zero", Toast.LENGTH_SHORT).show(); }
        }));
        final EditText[] names = new EditText[3];
        for (int i = 0; i < 3; i++) names[i] = words(into, "Name of button " + (i + 1), b.name(i));
        add(into, button("Save names", 0, CREAM, v -> {
            for (int i = 0; i < 3; i++) b.name(i, names[i].getText().toString());
            changed();
        }));
        final EditText warn = words(into, "Warning colour after % used", String.valueOf(b.warn()));
        final EditText alert = words(into, "Alert colour after % used", String.valueOf(b.alert()));
        warn.setInputType(InputType.TYPE_CLASS_NUMBER);
        alert.setInputType(InputType.TYPE_CLASS_NUMBER);
        add(into, button("Save limits", 0, CREAM, v -> {
            try {
                int a = Integer.parseInt(warn.getText().toString()), z = Integer.parseInt(alert.getText().toString());
                if (a < 1 || z <= a || z > 99) throw new IllegalArgumentException();
                b.thresholds(a, z);
                changed();
            } catch (RuntimeException e) {
                Toast.makeText(this, "Use 1 to 99, with alert higher than warning", Toast.LENGTH_SHORT).show();
            }
        }));
        add(into, button("Zora pet: " + (b.on("pet") ? "On" : "Off"), 0, CREAM, v -> { b.toggle("pet"); changed(); }));
        add(into, button("Zora voice: " + (b.on("voice") ? "On" : "Off"), 0, CREAM, v -> { b.toggle("voice"); changed(); }));
        add(into, button("Share this month's report", 0, CREAM, v -> startActivity(Intent.createChooser(
                new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, b.report()), "Share report"))));
    }

    /** Zora's chat window: type or speak, and she answers or does it. */
    private void talk() {
        if (chat != null && chat.isShowing()) return;
        LinearLayout box = column();
        box.setPadding(dp(18), dp(12), dp(18), dp(18));
        box.addView(new Pet(this, GOLD, b.level()), new LinearLayout.LayoutParams(-1, dp(90)));
        answer = text(box, "Hi, I'm Zora. Try \"add chai\", \"spent 80 on taxi\", \"can I spend 500\" or \"advice\".", 16, CREAM);
        answer.setGravity(Gravity.CENTER);
        final EditText input = new EditText(this);
        input.setHint("Ask Zora…");
        input.setSingleLine();
        input.setTextColor(CREAM);
        input.setHintTextColor((CREAM & 0x00FFFFFF) | 0x88000000);
        input.setBackgroundTintList(android.content.res.ColorStateList.valueOf(GOLD));
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        final Runnable send = () -> {
            String said = input.getText().toString().trim();
            if (!said.isEmpty()) { input.setText(""); ask(said); }
        };
        input.setOnEditorActionListener((v, id, event) -> {
            if (event == null || event.getAction() == KeyEvent.ACTION_DOWN) send.run();
            return true;
        });
        box.addView(input);
        add(box, button("Ask", 1, 0xFF241705, v -> send.run()));
        add(box, button("🎤  Speak", 0, CREAM, v -> {
            voice.stop();
            try {
                startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN"), 7);
            } catch (android.content.ActivityNotFoundException e) {
                answer.setText("This phone has no voice input. Please type instead.");
            }
        }));
        add(box, button("Advice", 0, CREAM, v -> ask("advice")));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        chat = new AlertDialog.Builder(this).setView(scroll).create();
        chat.getWindow().setBackgroundDrawable(Look.box(Look.shade(k.colour(1), 2.2f), GOLD, dp(22)));
        chat.show();
        input.requestFocus();
    }

    private void say(String words) {
        if (answer != null) answer.setText(words);
        if (speechReady && b.on("voice")) voice.speak(words.replace("₹", "rupees ").replace("OMR", "rials"), TextToSpeech.QUEUE_FLUSH, null, "zora");
    }

    private void ask(String said) {
        Brain.Command c = Brain.read(said, b.names());
        long amount = Math.round(c.amount * 1000);
        switch (c.what) {
            case ADD:
                for (int i = 0; i < c.count; i++) {
                    if (amount > 0) b.add(b.name(c.index), amount); else b.add(c.index);
                }
                changed();
                say("Added " + (c.count > 1 ? c.count + " × " : "") + b.name(c.index) + ". " + b.money(b.left()) + " left.");
                break;
            case CUSTOM:
                if (amount <= 0) { say("That amount is too small."); break; }
                b.add(c.word, amount);
                changed();
                say("Added " + b.money(amount) + " for " + c.word + ". " + b.money(b.left()) + " left.");
                break;
            case UNDO:
                if (b.items().isEmpty()) { say("There is nothing to undo."); break; }
                b.undo();
                changed();
                say("Undone. " + b.money(b.left()) + " left.");
                break;
            case RESET:
                say("Please confirm the reset.");
                new AlertDialog.Builder(this).setTitle("Reset this month?")
                        .setMessage("This clears this month's " + b.cur() + " expenses.")
                        .setPositiveButton("Reset", (d, w) -> { b.reset(); changed(); say("This month is reset."); })
                        .setNegativeButton("Cancel", null).show();
                break;
            case BUDGET:
                if (amount <= 0) { say("The budget must be above zero."); break; }
                b.save(amount, new long[]{b.price(0), b.price(1), b.price(2)});
                changed();
                say("Your monthly budget is now " + b.money(amount) + ".");
                break;
            case AFFORD:
                long cost = amount > 0 ? amount : b.price(c.index);
                say(cost > b.left() ? "No. That is " + b.money(cost - b.left()) + " more than you have left."
                        : cost > b.today() ? "You can, but it is above today's " + b.money(b.today()) + ". Spend less tomorrow."
                        : "Yes. It fits within today's " + b.money(b.today()) + ".");
                break;
            case BALANCE:
                say("You have " + b.money(b.left()) + " left of " + b.money(b.limit()) + ". You spent " + b.money(b.spent()) + ".");
                break;
            case TODAY:
                say("Today you can spend " + b.money(b.today()) + ".");
                break;
            case ADVICE:
                say(b.advice());
                break;
            case RECENT:
                say(b.recent());
                break;
            case OPEN:
                say("Opening " + c.word + ".");
                visit(LINKS[c.word.equals("instagram") ? 0 : c.word.equals("youtube") ? 1 : 2]);
                break;
            case CURRENCY:
                b.setCur(c.word);
                changed();
                say("Now using " + c.word + ".");
                break;
            case HELLO:
                say("Hello! You have " + b.money(b.left()) + " left this month.");
                break;
            default:
                say("I can add or undo expenses, check your balance, set your budget, open your links and give advice. Try \"add food\".");
        }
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
