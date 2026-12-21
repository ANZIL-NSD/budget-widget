package com.mybudget.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.RemoteViews;

public class BudgetWidget extends AppWidgetProvider {
    private static final int[] BUTTONS = {R.id.b0, R.id.b1, R.id.b2};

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
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        int level = b.level();
        int text = b.heroText();
        v.setInt(R.id.root, "setBackgroundResource", b.panel());
        v.setInt(R.id.hero, "setBackgroundResource", b.hero());
        v.setTextViewText(R.id.left, b.money(b.left()));
        v.setTextViewText(R.id.sub, "left of " + b.money(b.limit()) + " · " + b.status());
        v.setTextViewText(R.id.today, "Today you can spend " + b.money(b.today()));
        v.setTextViewText(R.id.recent, b.recent());
        for (int id : new int[]{R.id.brand, R.id.left, R.id.sub, R.id.today}) v.setTextColor(id, text);
        v.setProgressBar(R.id.bar, 100, b.percent(), false);
        v.setProgressBar(R.id.barLight, 100, b.percent(), false);
        v.setViewVisibility(R.id.bar, level == 2 ? View.GONE : View.VISIBLE);
        v.setViewVisibility(R.id.barLight, level == 2 ? View.VISIBLE : View.GONE);
        for (int i = 0; i < 3; i++) {
            v.setTextViewText(BUTTONS[i], Budget.NAMES[i] + "\n" + b.money(b.price(i)));
            v.setOnClickPendingIntent(BUTTONS[i], tap(c, "add" + i, i));
        }
        v.setOnClickPendingIntent(R.id.undo, tap(c, "undo", 3));
        v.setOnClickPendingIntent(R.id.left, PendingIntent.getActivity(c, 4, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
        return v;
    }

    private static PendingIntent tap(Context c, String action, int code) {
        Intent i = new Intent(c, BudgetWidget.class).setAction(action);
        return PendingIntent.getBroadcast(c, code, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
