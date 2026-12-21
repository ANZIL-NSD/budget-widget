package com.mybudget.widget;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;

/** Everything the user can change about the appearance. */
class Look {
    static final String[] PARTS = {"Main card", "Background", "Buttons", "Lights and highlights", "Text"};
    static final String[] PRESETS = {"Ruby", "Emerald", "Sapphire", "Amethyst", "Noir"};
    private static final int[][] COLOURS = {
        {0xFF8A1538, 0xFF14040A, 0xFFA61B42, 0xFFF5D67B, 0xFFFFF1C9},
        {0xFF0F6B4F, 0xFF03140F, 0xFF118561, 0xFFF5D67B, 0xFFF2FFF8},
        {0xFF17408B, 0xFF040B1C, 0xFF2456B8, 0xFF9BD4FF, 0xFFF0F6FF},
        {0xFF5B2182, 0xFF11051C, 0xFF7B2FB0, 0xFFF0B6FF, 0xFFFBF0FF},
        {0xFF26262B, 0xFF000000, 0xFF33333A, 0xFFD9B25F, 0xFFF4F0E6}};
    private final SharedPreferences p;

    Look(Context c) { p = c.getSharedPreferences("look", Context.MODE_PRIVATE); }

    int colour(int part) { return p.getInt("c" + part, COLOURS[0][part]); }
    void colour(int part, int value) { p.edit().putInt("c" + part, value).apply(); }
    void preset(int n) { for (int i = 0; i < PARTS.length; i++) colour(i, COLOURS[n][i]); }
    int text() { return p.getInt("text", 100); }
    void text(int percent) { p.edit().putInt("text", percent).apply(); }
    boolean lights() { return p.getBoolean("lights", true); }
    boolean rainbow() { return p.getBoolean("rainbow", false); }
    void flip(String key, boolean now) { p.edit().putBoolean(key, !now).apply(); }
    int speed() { return p.getInt("speed", 5); }
    void speed(int v) { p.edit().putInt("speed", v).apply(); }
    void reset() { p.edit().clear().apply(); }

    /** The main card turns amber over 50% used and alert red over 80%, whatever the colour chosen. */
    int card(int level) { return level == 2 ? 0xFFE0103A : level == 1 ? 0xFF9A6413 : colour(0); }
    int cardText(int level) { return level == 0 ? colour(4) : 0xFFFFF6DC; }

    static int shade(int c, float f) {
        return Color.rgb(Math.min(255, (int) (Color.red(c) * f)), Math.min(255, (int) (Color.green(c) * f)), Math.min(255, (int) (Color.blue(c) * f)));
    }
    static GradientDrawable box(int colour, int stroke, float radius) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{shade(colour, 1.15f), shade(colour, 0.5f)});
        g.setCornerRadius(radius);
        g.setStroke(Math.max(1, (int) (radius / 14)), (stroke & 0x00FFFFFF) | 0xAA000000);
        return g;
    }
    /** A raised button: a darker base edge under a lit face that sinks when pressed. */
    static Drawable button(int colour, int stroke, float d) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, face(shade(colour, 0.8f), stroke, d, 3, 1));
        s.addState(new int[]{}, face(colour, stroke, d, 0, 5));
        return s;
    }
    static LayerDrawable face(int colour, int stroke, float d, int top, int bottom) {
        GradientDrawable base = new GradientDrawable();
        base.setColor(shade(colour, 0.3f));
        base.setCornerRadius(14 * d);
        LayerDrawable l = new LayerDrawable(new Drawable[]{base, box(colour, stroke, 14 * d)});
        l.setLayerInset(0, 0, (int) (top * d), 0, 0);
        l.setLayerInset(1, 0, (int) (top * d), 0, (int) (bottom * d));
        return l;
    }
    static Bitmap picture(Drawable x, int w, int h) {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        x.setBounds(0, 0, w, h);
        x.draw(new Canvas(b));
        return b;
    }
}
