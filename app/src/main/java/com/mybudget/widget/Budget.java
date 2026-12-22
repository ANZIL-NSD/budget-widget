package com.mybudget.widget;

import android.content.Context;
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

    String status() { return new String[]{"On track", "Over " + warn() + "% used", "LIMIT ALERT: over " + alert() + "%"}[level()]; }

    int warn() { return p.getInt("warn", 50); }
    int alert() { return p.getInt("alert", 80); }
    void thresholds(int warn, int alert) { p.edit().putInt("warn", warn).putInt("alert", alert).apply(); }
    String name(int i) { return p.getString("name" + i, NAMES[i]); }
    String[] names() { return new String[]{name(0), name(1), name(2)}; }
    void name(int i, String value) {
        String v = clean(value);
        p.edit().putString("name" + i, v.isEmpty() ? NAMES[i] : v).apply();
    }
    private static String clean(String s) {
        String v = s.replaceAll("[,\\r\\n]", " ").trim();
        return v.length() > 14 ? v.substring(0, 14).trim() : v;
    }
    boolean on(String key) { return p.getBoolean(key, true); }
    void toggle(String key) { p.edit().putBoolean(key, !on(key)).apply(); }
    void add(String name, long amount) {
        List<String[]> l = items();
        String v = clean(name);
        l.add(new String[]{v.isEmpty() ? "Other" : v, String.valueOf(amount), String.valueOf(System.currentTimeMillis())});
        write(l);
    }
    String report() {
        StringBuilder s = new StringBuilder("Anzora Budget Planner\n");
        for (String[] e : items())
            s.append(new SimpleDateFormat("d MMM", Locale.US).format(new Date(Long.parseLong(e[2])))).append("  ")
             .append(e[0]).append("  ").append(money(Long.parseLong(e[1]))).append('\n');
        return s.append("Spent: ").append(money(spent())).append("\nLeft: ").append(money(left())).toString();
    }
    /** Short, practical advice worked out from this month's numbers. */
    String advice() {
        if (left() < 0) return "You are " + money(-left()) + " over budget. Stick to essentials until the 1st.";
        Calendar c = Calendar.getInstance();
        int passed = c.get(Calendar.DAY_OF_MONTH) * 100 / c.getActualMaximum(Calendar.DAY_OF_MONTH);
        String s = percent() > passed + 10 ? "You are spending faster than the month is passing: " + percent() + "% used, " + passed + "% of the month gone."
                : "Good pace: " + percent() + "% used, " + passed + "% of the month gone.";
        java.util.Map<String, Long> sum = new java.util.HashMap<>();
        for (String[] e : items()) sum.merge(e[0], Long.parseLong(e[1]), Long::sum);
        String top = null;
        for (String k : sum.keySet()) if (top == null || sum.get(k) > sum.get(top)) top = k;
        if (top != null) s += " Your biggest cost is " + top + " at " + money(sum.get(top)) + ".";
        return s + " Keep today under " + money(today()) + ".";
    }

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
            { String[] e = line.trim().split(","); if (e.length == 3) out.add(e); }
        return out;
    }
    private void write(List<String[]> list) {
        StringBuilder s = new StringBuilder();
        for (String[] e : list) s.append(s.length() == 0 ? "" : "\n").append(String.join(",", e));
        p.edit().putString(cur() + "month", month()).putString(cur() + "items", s.toString()).apply();
    }
    void add(int i) {
        List<String[]> l = items();
        l.add(new String[]{name(i), String.valueOf(price(i)), String.valueOf(System.currentTimeMillis())});
        write(l);
    }
    void reset() { write(new ArrayList<>()); }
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
    int level() { return spent() * 100 > limit() * alert() ? 2 : spent() * 100 > limit() * warn() ? 1 : 0; }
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
