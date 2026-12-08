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
 * Looping illustration of "Reply and other buttons": an opened notification with its buttons,
 * a tap on Reply, the small reply box appears, a message is typed, and a tap on Send closes it.
 * Drawn with the widget's own colors, like the other two animations.
 */
public class ActionsDemoView extends View {

    private static final long LOOP_MS = 6400;

    private final float dp;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();
    private ValueAnimator anim;
    private float t;

    private final int cCard, cPrimary, cSecondary, cAccent, cPill, cOnPill, cOnAccent;

    public ActionsDemoView(Context c, AttributeSet a) {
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
        text.setTextAlign(Paint.Align.CENTER);
        text.setFakeBoldText(true);
        setContentDescription("Animation: an opened notification shows its buttons. Tap Reply, "
                + "type a message in the small box that appears, and tap Send.");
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
        setMeasuredDimension(MeasureSpec.getSize(w), Math.round(244 * dp));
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

        // Timeline: tap Reply, the box appears, typing, tap Send, the box goes, fade out and in.
        float box = ease(t, 0.18f, 0.28f) * (1 - ease(t, 0.68f, 0.78f));
        float typed = ease(t, 0.32f, 0.52f);
        float fadeOut = ease(t, 0.90f, 0.95f);
        float fadeIn = ease(t, 0.95f, 1.0f);
        float global = t >= 0.95f ? fadeIn : 1f - fadeOut;

        // ---- the opened notification
        float cardH = 136 * dp;
        fill.setColor(alpha(cCard, global));
        r.set(left, top, right, top + cardH);
        c.drawRoundRect(r, 20 * dp, 20 * dp, fill);

        float iconCx = left + 14 * dp + 18 * dp, iconCy = top + 12 * dp + 18 * dp;
        fill.setColor(alpha(cAccent, global));
        c.drawCircle(iconCx, iconCy, 18 * dp, fill);
        fill.setColor(alpha(cOnAccent, global));
        c.drawCircle(iconCx, iconCy, 6 * dp, fill);

        // Arrow button, pointing up because the notification is open.
        float chX = right - 14 * dp - 12 * dp, chY = top + 12 * dp + 12 * dp;
        fill.setColor(alpha(cPill, global));
        c.drawCircle(chX, chY, 12 * dp, fill);
        stroke.setColor(alpha(cOnPill, global));
        stroke.setStrokeWidth(2 * dp);
        path.reset();
        path.moveTo(chX - 5 * dp, chY + 2.5f * dp);
        path.lineTo(chX, chY - 2.5f * dp);
        path.lineTo(chX + 5 * dp, chY + 2.5f * dp);
        c.drawPath(path, stroke);

        float contentL = left + 60 * dp;
        float fullW = chX - 24 * dp - contentL;
        bar(c, contentL, top + 13 * dp, 64 * dp, 7 * dp, cSecondary, 0.45f * global);
        bar(c, contentL, top + 27 * dp, Math.min(120 * dp, fullW), 9 * dp, cPrimary, 0.7f * global);
        bar(c, contentL, top + 45 * dp, fullW, 8 * dp, cSecondary, 0.4f * global);
        bar(c, contentL, top + 59 * dp, fullW, 8 * dp, cSecondary, 0.4f * global);
        bar(c, contentL, top + 73 * dp, fullW * 0.6f, 8 * dp, cSecondary, 0.4f * global);

        // The notification's own buttons.
        text.setTextSize(12 * dp);
        float pillT = top + 94 * dp, pillH = 28 * dp;
        float replyW = 62 * dp, readW = 104 * dp;
        float replyL = contentL, readL = contentL + replyW + 8 * dp;
        pill(c, replyL, pillT, replyW, pillH, "Reply", global);
        if (readL + readW <= right - 8 * dp) pill(c, readL, pillT, readW, pillH, "Mark as read", global);
        float replyCx = replyL + replyW / 2, replyCy = pillT + pillH / 2;

        // ---- the reply box, over a dimmed notification
        float bL = left + 18 * dp, bR = right - 18 * dp;
        float bT = top + 78 * dp + (1 - box) * 14 * dp, bB = bT + 142 * dp;
        float sendCx = bR - 38 * dp, sendCy = bB - 24 * dp;
        float ba = box * global;
        if (ba > 0.01f) {
            fill.setColor(alpha(0xFF000000, 0.28f * ba));
            r.set(0, 0, w, getHeight());
            c.drawRect(r, fill);

            fill.setColor(alpha(cCard, ba));
            r.set(bL, bT, bR, bB);
            c.drawRoundRect(r, 24 * dp, 24 * dp, fill);
            stroke.setColor(alpha(cSecondary, 0.25f * ba));
            stroke.setStrokeWidth(1 * dp);
            c.drawRoundRect(r, 24 * dp, 24 * dp, stroke);

            float inL = bL + 20 * dp, inR = bR - 20 * dp;
            bar(c, inL, bT + 20 * dp, 96 * dp, 10 * dp, cPrimary, 0.75f * ba);          // who
            bar(c, inL, bT + 40 * dp, (inR - inL) * 0.7f, 7 * dp, cSecondary, 0.4f * ba); // what they said

            // Text box: the typed message grows, with a cursor at its end, over an underline.
            float lineY = bT + 84 * dp;
            float typedW = (inR - inL) * 0.62f * typed;
            bar(c, inL, lineY - 18 * dp, typedW, 8 * dp, cPrimary, 0.7f * ba);
            boolean blink = typed >= 1f ? ((int) (t * 40) % 2 == 0) : true;
            if (blink) {
                fill.setColor(alpha(cAccent, ba));
                r.set(inL + typedW + 3 * dp, lineY - 22 * dp, inL + typedW + 5 * dp, lineY - 6 * dp);
                c.drawRect(r, fill);
            }
            fill.setColor(alpha(cAccent, ba));
            r.set(inL, lineY, inR, lineY + 2 * dp);
            c.drawRect(r, fill);

            // Cancel and Send. Send lights up once something is typed.
            text.setTextSize(13 * dp);
            text.setColor(alpha(cAccent, ba));
            c.drawText("Cancel", sendCx - 70 * dp, sendCy + 4.5f * dp, text);
            text.setColor(alpha(cAccent, ba * lerp(0.35f, 1f, ease(typed, 0.05f, 0.25f))));
            c.drawText("Send", sendCx, sendCy + 4.5f * dp, text);
        }

        // ---- finger: taps Reply, waits while the message is typed, then taps Send
        float fa = 0, fx = 0, fy = 0;
        if (t >= 0.05f && t < 0.26f) {
            float m = ease(t, 0.05f, 0.12f);
            fx = lerp(replyCx + 30 * dp, replyCx, m);
            fy = lerp(replyCy + 70 * dp, replyCy, m);
            fa = ease(t, 0.05f, 0.09f) * (1 - ease(t, 0.20f, 0.25f));
        } else if (t >= 0.54f && t < 0.74f) {
            float m = ease(t, 0.55f, 0.62f);
            fx = lerp(sendCx - 20 * dp, sendCx, m);
            fy = lerp(sendCy + 50 * dp, sendCy, m);
            fa = ease(t, 0.54f, 0.58f) * (1 - ease(t, 0.68f, 0.73f));
        }
        if (fa > 0.01f) {
            fill.setColor(alpha(cPrimary, 0.28f * fa * global));
            c.drawCircle(fx, fy, 16 * dp, fill);
        }
        drawRipple(c, replyCx, replyCy, ease(t, 0.13f, 0.22f), global);
        drawRipple(c, sendCx, sendCy, ease(t, 0.63f, 0.72f), global);
    }

    private void pill(Canvas c, float x, float y, float w, float h, String label, float a) {
        fill.setColor(alpha(cPill, a));
        r.set(x, y, x + w, y + h);
        c.drawRoundRect(r, h / 2, h / 2, fill);
        text.setColor(alpha(cOnPill, a));
        c.drawText(label, x + w / 2, y + h / 2 + 4.2f * dp, text);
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
