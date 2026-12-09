package dev.anjelojcr.slimdroid.ui.java;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/**
 * Native Java hardware-accelerated Canvas View rendering a 270-degree circular battery gauge
 * with gradient arc, tick marks, center percentage readout, status subtitle, and smooth sweep animation.
 */
public class BatteryArcGaugeView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint percentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF();

    private int levelPct = 75;
    private float animatedPct = 75f;
    private boolean charging = false;
    private String subtitle = "Good · 31.0 °C";
    private int textColor = Color.WHITE;
    private int subTextColor = Color.parseColor("#9FB0C4");

    public BatteryArcGaugeView(Context context) {
        super(context);
        init();
    }

    public BatteryArcGaugeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(Color.parseColor("#243244"));

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);

        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeCap(Paint.Cap.ROUND);

        tickPaint.setStyle(Paint.Style.STROKE);
        tickPaint.setStrokeCap(Paint.Cap.ROUND);
        tickPaint.setColor(Color.parseColor("#384B63"));

        percentPaint.setTextAlign(Paint.Align.CENTER);
        percentPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        subPaint.setTextAlign(Paint.Align.CENTER);
        subPaint.setTypeface(Typeface.MONOSPACE);
    }

    public void setData(int levelPct, boolean charging, String subtitle, boolean darkTheme) {
        int clamped = Math.max(0, Math.min(100, levelPct));
        boolean levelChanged = this.levelPct != clamped;
        this.levelPct = clamped;
        this.charging = charging;
        this.subtitle = subtitle != null ? subtitle : "";
        this.textColor = darkTheme ? Color.parseColor("#EAF1F8") : Color.parseColor("#0F172A");
        this.subTextColor = darkTheme ? Color.parseColor("#9FB0C4") : Color.parseColor("#475569");
        trackPaint.setColor(darkTheme ? Color.parseColor("#233042") : Color.parseColor("#DCE5F2"));
        tickPaint.setColor(darkTheme ? Color.parseColor("#354860") : Color.parseColor("#CBD5E1"));

        if (levelChanged) {
            ValueAnimator anim = ValueAnimator.ofFloat(animatedPct, clamped);
            anim.setDuration(600L);
            anim.setInterpolator(new DecelerateInterpolator());
            anim.addUpdateListener(a -> {
                animatedPct = (float) a.getAnimatedValue();
                invalidate();
            });
            anim.start();
        } else {
            animatedPct = clamped;
            invalidate();
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desired = dp(184);
        int w = MeasureSpec.getSize(widthMeasureSpec);
        int h = resolveSize(desired, heightMeasureSpec);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float size = Math.min(w, h) - dp(20);
        float stroke = dp(14);
        float cx = w / 2f;
        float cy = h / 2f + dp(6);
        float r = size / 2f;

        arcBounds.set(cx - r, cy - r, cx + r, cy + r);

        trackPaint.setStrokeWidth(stroke);
        arcPaint.setStrokeWidth(stroke);
        glowPaint.setStrokeWidth(stroke + dp(6));
        tickPaint.setStrokeWidth(dp(2));

        // Subtle outer scale ticks along 270° arc
        int ticks = 18;
        float tickOuter = r + dp(10);
        float tickInner = r + dp(6);
        for (int i = 0; i <= ticks; i++) {
            double deg = 135.0 + (270.0 * i / ticks);
            double rad = Math.toRadians(deg);
            float x1 = cx + (float) (Math.cos(rad) * tickInner);
            float y1 = cy + (float) (Math.sin(rad) * tickInner);
            float x2 = cx + (float) (Math.cos(rad) * tickOuter);
            float y2 = cy + (float) (Math.sin(rad) * tickOuter);
            canvas.drawLine(x1, y1, x2, y2, tickPaint);
        }

        canvas.drawArc(arcBounds, 135f, 270f, false, trackPaint);

        int startColor;
        int endColor;
        if (levelPct <= 20 && !charging) {
            startColor = Color.parseColor("#EF4444");
            endColor = Color.parseColor("#F97316");
        } else if (charging) {
            startColor = Color.parseColor("#38BDF8");
            endColor = Color.parseColor("#22C55E");
        } else if (levelPct <= 40) {
            startColor = Color.parseColor("#F59E0B");
            endColor = Color.parseColor("#38BDF8");
        } else {
            startColor = Color.parseColor("#0EA5E9");
            endColor = Color.parseColor("#34D399");
        }

        LinearGradient shader = new LinearGradient(
                arcBounds.left, arcBounds.bottom, arcBounds.right, arcBounds.top,
                startColor, endColor, Shader.TileMode.CLAMP
        );
        arcPaint.setShader(shader);
        glowPaint.setColor(endColor);
        glowPaint.setAlpha(42);

        float sweep = Math.max(2f, (animatedPct / 100f) * 270f);
        canvas.drawArc(arcBounds, 135f, sweep, false, glowPaint);
        canvas.drawArc(arcBounds, 135f, sweep, false, arcPaint);

        // Center percentage text
        percentPaint.setColor(textColor);
        percentPaint.setTextSize(sp(34));
        String mainLabel = (charging ? "⚡ " : "") + Math.round(animatedPct) + "%";
        canvas.drawText(mainLabel, cx, cy + dp(4), percentPaint);

        // Bottom subtitle inside arc opening
        subPaint.setColor(subTextColor);
        subPaint.setTextSize(sp(11));
        canvas.drawText(subtitle, cx, cy + dp(26), subPaint);
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private float sp(int v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }
}
