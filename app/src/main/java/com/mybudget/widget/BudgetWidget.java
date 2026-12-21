package com.mybudget.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.graphics.Bitmap;
import android.util.TypedValue;
import android.widget.RemoteViews;

public class BudgetWidget extends AppWidgetProvider {
    @Override public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (a != null && a.startsWith("add")) { new Budget(c).add(Integer.parseInt(a.substring(3))); refresh(c); }
        else if ("undo".equals(a)) { new Budget(c).undo(); refresh(c); }
        else super.onReceive(c, i);
    }

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { refresh(c); }

    static void refresh(Context c) {
        AppWidgetManager.getInstance(c).updateAppWidget(new ComponentName(c, BudgetWidget.class), views(c));
    }

    static RemoteViews views(Context c) {
        Budget b = new Budget(c);
        Look k = new Look(c);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        int level = b.level(), accent = k.colour(3), ink = k.cardText(level);
        float size = Math.min(115, k.text()) / 100f;
        v.setImageViewBitmap(R.id.panel, Look.picture(Look.box(k.colour(1), accent, 48), 360, 360));
        v.setImageViewBitmap(R.id.cardbg, Look.picture(Look.box(k.card(level), accent, 40), 400, 180));
        v.setTextViewText(R.id.left, b.money(b.left()));
        v.setTextViewText(R.id.sub, "left of " + b.money(b.limit()) + " · " + b.status());
        v.setTextViewText(R.id.today, "Today you can spend " + b.money(b.today()));
        v.setTextViewText(R.id.recent, b.recent());
        int[] ids = {R.id.brand, R.id.left, R.id.sub, R.id.today, R.id.recent};
        float[] sizes = {10, 28, 11, 12, 11};
        for (int i = 0; i < ids.length; i++) {
            v.setTextViewTextSize(ids[i], TypedValue.COMPLEX_UNIT_SP, sizes[i] * size);
            v.setTextColor(ids[i], i == 4 ? k.colour(4) : ink);
        }
        v.setProgressBar(R.id.bar, 100, b.percent(), false);
        v.setViewVisibility(R.id.flip, k.lights() ? View.VISIBLE : View.GONE);
        int[] dots = {R.id.l0, R.id.l1, R.id.l2}, rgb = {0xFFFF4D6D, 0xFF4DFF88, 0xFF4DB8FF};
        for (int i = 0; i < 3; i++) v.setTextColor(dots[i], k.rainbow() ? rgb[i] : accent);
        v.setInt(R.id.flip, "setFlipInterval", 1100 - k.speed() * 100);

        float d = c.getResources().getDisplayMetrics().density;
        Bitmap face = Look.picture(Look.face(k.colour(2), accent, 2, 0, 5), 220, 110);
        int[] buttons = {R.id.b0, R.id.b1, R.id.b2, R.id.undo}, bgs = {R.id.b0bg, R.id.b1bg, R.id.b2bg, R.id.undobg}, labels = {R.id.b0t, R.id.b1t, R.id.b2t, R.id.undot};
        for (int i = 0; i < 4; i++) {
            v.setImageViewBitmap(bgs[i], face);
            v.setTextViewText(labels[i], i < 3 ? Budget.NAMES[i] + "\n" + b.money(b.price(i)) : "Undo");
            v.setTextColor(labels[i], k.colour(4));
            v.setTextViewTextSize(labels[i], TypedValue.COMPLEX_UNIT_SP, 12 * size);
            v.setOnClickPendingIntent(buttons[i], tap(c, i < 3 ? "add" + i : "undo", i));
        }
        v.setOnClickPendingIntent(R.id.left, PendingIntent.getActivity(c, 4, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
        return v;
    }

    private static PendingIntent tap(Context c, String action, int code) {
        Intent i = new Intent(c, BudgetWidget.class).setAction(action);
        return PendingIntent.getBroadcast(c, code, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
