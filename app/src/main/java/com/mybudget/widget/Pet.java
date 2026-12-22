package com.mybudget.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

/** Zora, a little glowing orb that floats and blinks. Her mood follows the budget. */
class Pet extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int glow, level;

    Pet(Context c, int glow, int level) {
        super(c);
        this.glow = glow;
        this.level = level;
        setContentDescription("Talk to Zora");
    }

    @Override protected void onDraw(Canvas c) {
        long t = SystemClock.uptimeMillis();
        float w = getWidth(), r = Math.min(w, getHeight()) * 0.36f;
        float x = w / 2, y = getHeight() / 2f + (float) Math.sin(t / 450.0) * r * 0.16f;
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(x, y, r * 1.4f, (glow & 0x00FFFFFF) | 0x99000000, glow & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r * 1.4f, paint);
        paint.setShader(new RadialGradient(x - r * 0.3f, y - r * 0.4f, r * 1.5f, 0xFFFFFFFF, glow, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, paint);
        paint.setShader(null);
        paint.setColor(0xFF2A0A14);
        float eye = t % 3200 < 160 ? r * 0.03f : r * 0.17f;
        c.drawOval(x - r * 0.45f, y - eye - r * 0.1f, x - r * 0.2f, y + eye - r * 0.1f, paint);
        c.drawOval(x + r * 0.2f, y - eye - r * 0.1f, x + r * 0.45f, y + eye - r * 0.1f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(r * 0.09f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        // smile, straight face, then worried
        if (level == 1) c.drawLine(x - r * 0.25f, y + r * 0.42f, x + r * 0.25f, y + r * 0.42f, paint);
        else c.drawArc(x - r * 0.35f, y + (level == 0 ? 0.05f : 0.38f) * r, x + r * 0.35f, y + (level == 0 ? 0.55f : 0.8f) * r,
                level == 0 ? 20 : 200, 140, false, paint);
        postInvalidateDelayed(40);
    }
}
