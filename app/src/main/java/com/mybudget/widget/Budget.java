package com.mybudget.widget;

import android.content.Context;
import android.content.res.Configuration;
import android.content.SharedPreferences;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** All money is stored in thousandths, so paise and baisa stay exact. */
class Budget {
    static final String[] NAMES = {"Chai", "Petrol", "Food"};
    private final SharedPreferences p;

    Budget(Context c) { p = c.getSharedPreferences("budget", Context.MODE_PRIVATE); }

    String theme() { return p.getString("theme", "Auto"); }
    void nextTheme() {
        String t = theme();
        p.edit().putString("theme", t.equals("Auto") ? "Light" : t.equals("Light") ? "Dark" : t.equals("Dark") ? "Night" : "Auto").apply();
    }
    boolean dark(Context c) {
        if (theme().equals("Auto")) return (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        return !theme().equals("Light");
    }
    int panel(Context c) { return theme().equals("Night") ? R.drawable.panel_night : dark(c) ? R.drawable.panel_dark : R.drawable.panel_light; }
    int hero() { return new int[]{R.drawable.lime, R.drawable.yellow, R.drawable.red}[level()]; }
    int heroText() { return level() == 2 ? 0xFFFFF1C9 : 0xFF171A12; }

    String cur() { return p.getString("cur", "INR"); }
    void setCur(String c) { p.edit().putString("cur", c).apply(); }
    private boolean omr() { return cur().equals("OMR"); }

    long limit() { return p.getLong(cur() + "limit", omr() ? 70000 : 15000000); }
    long price(int i) {
        long[] d = omr() ? new long[]{100, 3000, 1000} : new long[]{20000, 500000, 150000};
        return p.getLong(cur() + "price" + i, d[i]);
    }
    void save(long limit, long[] prices) {
        SharedPreferences.Editor e = p.edit().putLong(cur() + "limit", limit);
        for (int i = 0; i < 3; i++) e.putLong(cur() + "price" + i, prices[i]);
        e.apply();
    }

    private static String month() { return new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date()); }

    /** This month's expenses, oldest first, each as "name,amount,time". */
    List<String[]> items() {
        List<String[]> out = new ArrayList<>();
        if (!p.getString(cur() + "month", "").equals(month())) return out;
        for (String line : p.getString(cur() + "items", "").split("\n"))
            if (!line.isEmpty()) out.add(line.split(","));
        return out;
    }
    private void write(List<String[]> list) {
        StringBuilder s = new StringBuilder();
        for (String[] e : list) s.append(String.join(",", e)).append('\n');
        p.edit().putString(cur() + "month", month()).putString(cur() + "items", s.toString()).apply();
    }
    void add(int i) {
        List<String[]> l = items();
        l.add(new String[]{NAMES[i], String.valueOf(price(i)), String.valueOf(System.currentTimeMillis())});
        write(l);
    }
    void undo() {
        List<String[]> l = items();
        if (!l.isEmpty()) { l.remove(l.size() - 1); write(l); }
    }

    long spent() {
        long s = 0;
        for (String[] e : items()) s += Long.parseLong(e[1]);
        return s;
    }
    long left() { return limit() - spent(); }
    int percent() { return (int) Math.min(100, spent() * 100 / Math.max(1, limit())); }
    /** 0 lime, 1 yellow (over 50% used), 2 red (over 80% used). */
    int level() { return spent() * 100 > limit() * 80 ? 2 : spent() * 100 > limit() * 50 ? 1 : 0; }
    int daysLeft() {
        Calendar c = Calendar.getInstance();
        return c.getActualMaximum(Calendar.DAY_OF_MONTH) - c.get(Calendar.DAY_OF_MONTH) + 1;
    }
    long today() {
        long step = omr() ? 1 : 1000;
        return Math.max(0, left()) / daysLeft() / step * step;
    }
    String money(long v) {
        String n = new DecimalFormat(omr() ? "#,##0.000" : "#,##0.##").format(Math.abs(v) / 1000.0);
        return (v < 0 ? "-" : "") + (omr() ? "OMR " : "₹") + n;
    }
    String recent() {
        List<String[]> l = items();
        StringBuilder s = new StringBuilder();
        for (int i = l.size() - 1; i >= 0 && i >= l.size() - 3; i--) {
            String day = new SimpleDateFormat("d MMM", Locale.US).format(new Date(Long.parseLong(l.get(i)[2])));
            s.append(l.get(i)[0]).append("  ").append(money(Long.parseLong(l.get(i)[1]))).append("  ·  ").append(day).append('\n');
        }
        return s.length() == 0 ? "No expenses yet this month" : s.toString().trim();
    }
}
