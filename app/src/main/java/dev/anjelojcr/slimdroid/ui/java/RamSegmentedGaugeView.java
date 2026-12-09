package dev.anjelojcr.slimdroid.ui.java;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/**
 * Native Java hardware-accelerated Canvas View rendering a multi-segment rounded RAM bar
 * (Kernel/Hardware, Android System, Active Apps, Cached Apps, Truly Free) with smooth animation.
 */
public class RamSegmentedGaugeView extends View {

    private final Paint segmentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF barRect = new RectF();
    private final RectF segRect = new RectF();

    private long totalMb = 8192L;
    private long kernelMb = 1024L;
    private long systemMb = 1200L;
    private long appsMb = 1800L;
    private long cachedMb = 1600L;
    private long freeMb = 2568L;
    private float animProgress = 1f;

    public static final int COLOR_KERNEL = Color.parseColor("#8B5CF6");
    public static final int COLOR_SYSTEM = Color.parseColor("#38BDF8");
    public static final int COLOR_APPS = Color.parseColor("#F59E0B");
    public static final int COLOR_CACHED = Color.parseColor("#14B8A6");
    public static final int COLOR_FREE = Color.parseColor("#22C55E");

    public RamSegmentedGaugeView(Context context) {
        super(context);
        init();
    }

    public RamSegmentedGaugeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        trackPaint.setStyle(Paint.Style.FILL);
        trackPaint.setColor(Color.parseColor("#1E293B"));
        segmentPaint.setStyle(Paint.Style.FILL);
    }

    public void setBreakdown(long totalMb, long kernelMb, long systemMb, long appsMb, long cachedMb, long freeMb) {
        boolean changed = this.totalMb != totalMb || this.appsMb != appsMb || this.kernelMb != kernelMb;
        this.totalMb = Math.max(1L, totalMb);
        this.kernelMb = Math.max(0L, kernelMb);
        this.systemMb = Math.max(0L, systemMb);
        this.appsMb = Math.max(0L, appsMb);
        this.cachedMb = Math.max(0L, cachedMb);
        this.freeMb = Math.max(0L, freeMb);
        if (changed) {
            ValueAnimator animator = ValueAnimator.ofFloat(0.25f, 1f);
            animator.setDuration(520L);
            animator.setInterpolator(new DecelerateInterpolator());
            animator.addUpdateListener(a -> {
                animProgress = (float) a.getAnimatedValue();
                invalidate();
            });
            animator.start();
        } else {
            invalidate();
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredHeight = dp(26);
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = resolveSize(desiredHeight, heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float barH = dp(18);
        float top = (h - barH) / 2f;
        float radius = barH / 2f;

        barRect.set(0f, top, w, top + barH);
        canvas.drawRoundRect(barRect, radius, radius, trackPaint);

        long sum = kernelMb + systemMb + appsMb + cachedMb + freeMb;
        if (sum <= 0L) sum = totalMb;

        int save = canvas.save();
        android.graphics.Path clipPath = new android.graphics.Path();
        clipPath.addRoundRect(barRect, radius, radius, android.graphics.Path.Direction.CW);
        canvas.clipPath(clipPath);

        float gap = dp(2);
        long[] values = new long[]{kernelMb, systemMb, appsMb, cachedMb, freeMb};
        int[] colors = new int[]{COLOR_KERNEL, COLOR_SYSTEM, COLOR_APPS, COLOR_CACHED, COLOR_FREE};

        float cursor = 0f;
        float usableW = w * animProgress;
        for (int i = 0; i < values.length; i++) {
            if (values[i] <= 0L) continue;
            float segW = (values[i] / (float) sum) * usableW;
            if (segW < 1f) continue;
            segmentPaint.setColor(colors[i]);
            float right = Math.min(w, cursor + segW - (i < values.length - 1 ? gap * 0.5f : 0f));
            if (right > cursor) {
                segRect.set(cursor, top, right, top + barH);
                canvas.drawRect(segRect, segmentPaint);
            }
            cursor += segW;
        }
        canvas.restoreToCount(save);
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics()
        ));
    }
}
