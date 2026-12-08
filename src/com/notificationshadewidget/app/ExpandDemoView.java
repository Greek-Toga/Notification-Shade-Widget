package com.notificationshadewidget.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * Looping illustration of "See the full notification": a closed notification with its arrow,
 * a tap on the arrow, the notification opens to show all its text and its picture, then a
 * second tap closes it again. Drawn with the widget's own colors, like DemoView.
 */
public class ExpandDemoView extends View {

    private static final long LOOP_MS = 5600;

    private final float dp;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();
    private ValueAnimator anim;
    private float t;

    private final int cCard, cPrimary, cSecondary, cAccent, cPill, cOnPill, cOnAccent;

    public ExpandDemoView(Context c, AttributeSet a) {
        super(c, a);
        dp = getResources().getDisplayMetrics().density;
        cCard = c.getColorStateList(R.color.card).getDefaultColor() | 0xFF000000;
        cPrimary = c.getColor(R.color.text_primary);
        cSecondary = c.getColor(R.color.text_secondary);
        cAccent = c.getColor(R.color.icon_circle);
        cOnAccent = c.getColor(R.color.on_icon_circle);
        cPill = c.getColor(R.color.pill_bg);
        cOnPill = c.getColor(R.color.on_pill);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        setContentDescription("Animation: tap the arrow on a notification to open it and see the "
                + "full text and picture, then tap the arrow again to close it.");
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(LOOP_MS);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setInterpolator(new LinearInterpolator());
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator va) {
                t = (float) va.getAnimatedValue();
                invalidate();
            }
        });
        anim.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (anim != null) anim.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), Math.round(236 * dp));
    }

    /** 0 before a, 1 after b, eased in between. */
    private static float ease(float t, float a, float b) {
        if (t <= a) return 0f;
        if (t >= b) return 1f;
        float x = (t - a) / (b - a);
        return x * x * (3 - 2 * x);
    }

    private static float lerp(float a, float b, float f) { return a + (b - a) * f; }

    private static int alpha(int color, float a) {
        int base = (color >>> 24);
        return (color & 0x00FFFFFF) | (Math.round(base * Math.max(0, Math.min(1, a))) << 24);
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth();
        float pad = 12 * dp;
        float left = pad, right = w - pad, top = 10 * dp;

        // Timeline: tap, open, hold, tap, close, fade out and back in.
        float open = ease(t, 0.18f, 0.32f) * (1 - ease(t, 0.62f, 0.76f));
        float fadeOut = ease(t, 0.88f, 0.94f);
        float fadeIn = ease(t, 0.94f, 1.0f);
        float global = t >= 0.94f ? fadeIn : 1f - fadeOut;

        float closedH = 80 * dp, openH = 212 * dp;
        float cardH = lerp(closedH, openH, open);

        // Card
        fill.setColor(alpha(cCard, global));
        r.set(left, top, right, top + cardH);
        c.drawRoundRect(r, 20 * dp, 20 * dp, fill);

        // App icon
        float iconCx = left + 14 * dp + 18 * dp, iconCy = top + 12 * dp + 18 * dp;
        fill.setColor(alpha(cAccent, global));
        c.drawCircle(iconCx, iconCy, 18 * dp, fill);
        fill.setColor(alpha(cOnAccent, global));
        c.drawCircle(iconCx, iconCy, 6 * dp, fill);

        // Arrow button: beside the text when closed, at the top corner when open.
        float chX = right - 14 * dp - 12 * dp;
        float chY = lerp(top + closedH / 2, top + 12 * dp + 12 * dp, open);
        fill.setColor(alpha(cPill, global));
        c.drawCircle(chX, chY, 12 * dp, fill);
        stroke.setColor(alpha(cOnPill, global));
        stroke.setStrokeWidth(2 * dp);
        c.save();
        c.rotate(180 * open, chX, chY);
        path.reset();
        path.moveTo(chX - 5 * dp, chY - 2.5f * dp);
        path.lineTo(chX, chY + 2.5f * dp);
        path.lineTo(chX + 5 * dp, chY - 2.5f * dp);
        c.drawPath(path, stroke);
        c.restore();

        // Text: header, title and two lines when closed (the second cut short, as "...").
        float contentL = left + 60 * dp;
        float textR = chX - 12 * dp - 12 * dp;
        float fullW = textR - contentL;
        bar(c, contentL, top + 13 * dp, 64 * dp, 7 * dp, cSecondary, 0.45f * global);
        bar(c, contentL, top + 27 * dp, Math.min(120 * dp, fullW), 9 * dp, cPrimary, 0.7f * global);
        bar(c, contentL, top + 45 * dp, fullW, 8 * dp, cSecondary, 0.4f * global);
        bar(c, contentL, top + 59 * dp, lerp(fullW * 0.55f, fullW, open), 8 * dp, cSecondary, 0.4f * global);

        // Opened: the rest of the text and the picture.
        float more = open * global;
        if (more > 0.01f) {
            c.save();
            c.clipRect(left, top, right, top + cardH);
            bar(c, contentL, top + 73 * dp, fullW, 8 * dp, cSecondary, 0.4f * more);
            bar(c, contentL, top + 87 * dp, fullW, 8 * dp, cSecondary, 0.4f * more);
            bar(c, contentL, top + 101 * dp, fullW * 0.6f, 8 * dp, cSecondary, 0.4f * more);

            float pT = top + 120 * dp, pB = top + 198 * dp, pR = right - 14 * dp;
            fill.setColor(alpha(cPill, more));
            r.set(contentL, pT, pR, pB);
            c.drawRoundRect(r, 12 * dp, 12 * dp, fill);
            // A tiny landscape so it reads as a photo: a sun and two hills.
            fill.setColor(alpha(cOnPill, 0.45f * more));
            c.drawCircle(pR - 30 * dp, pT + 24 * dp, 9 * dp, fill);
            path.reset();
            path.moveTo(contentL + 14 * dp, pB - 12 * dp);
            path.lineTo(contentL + 50 * dp, pT + 30 * dp);
            path.lineTo(contentL + 78 * dp, pB - 30 * dp);
            path.lineTo(contentL + 96 * dp, pT + 44 * dp);
            path.lineTo(contentL + 130 * dp, pB - 12 * dp);
            path.close();
            c.drawPath(path, fill);
            c.restore();
        }

        // Finger: comes in and taps the arrow to open, then comes back and taps it to close.
        float fa = 0, m = 0;
        if (t >= 0.06f && t < 0.30f) {
            m = ease(t, 0.06f, 0.13f);
            fa = ease(t, 0.06f, 0.10f) * (1 - ease(t, 0.20f, 0.24f));
        } else if (t >= 0.44f && t < 0.70f) {
            m = ease(t, 0.48f, 0.56f);
            fa = ease(t, 0.46f, 0.50f) * (1 - ease(t, 0.62f, 0.66f));
        }
        if (fa > 0.01f) {
            float fx = lerp(chX + 26 * dp, chX, m);
            float fy = lerp(chY + 60 * dp, chY, m);
            fill.setColor(alpha(cPrimary, 0.28f * fa * global));
            c.drawCircle(fx, fy, 16 * dp, fill);
        }
        drawRipple(c, chX, chY, ease(t, 0.14f, 0.24f), global);
        drawRipple(c, chX, chY, ease(t, 0.58f, 0.68f), global);
    }

    private void drawRipple(Canvas c, float x, float y, float p, float global) {
        if (p <= 0 || p >= 1) return;
        stroke.setColor(alpha(cAccent, (1 - p) * 0.8f * global));
        stroke.setStrokeWidth(2 * dp);
        c.drawCircle(x, y, lerp(8 * dp, 26 * dp, p), stroke);
    }

    private void bar(Canvas c, float x, float y, float w, float h, int color, float a) {
        if (w <= 0) return;
        fill.setColor(alpha(color, a));
        r.set(x, y, x + w, y + h);
        c.drawRoundRect(r, h / 2, h / 2, fill);
    }
}
