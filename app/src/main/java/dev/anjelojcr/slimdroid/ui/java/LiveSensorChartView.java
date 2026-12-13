package dev.anjelojcr.slimdroid.ui.java;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * Hardware-accelerated 3-axis live sensor waveform Canvas view (X/Y/Z).
 */
public class LiveSensorChartView extends View {
    private static final int MAX_POINTS = 60;

    private final float[] xBuf = new float[MAX_POINTS];
    private final float[] yBuf = new float[MAX_POINTS];
    private final float[] zBuf = new float[MAX_POINTS];
    private int count = 0;
    private float rangeAbs = 12f;
    private String unit = "m/s²";
    private String header = "Accelerometer";

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint xPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint yPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint zPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path linePath = new Path();
    private final RectF cardRect = new RectF();

    public LiveSensorChartView(Context context) {
        this(context, null);
    }

    public LiveSensorChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        float d = context.getResources().getDisplayMetrics().density;

        bgPaint.setColor(0xFF0C121E);
        bgPaint.setStyle(Paint.Style.FILL);

        gridPaint.setColor(0x22FFFFFF);
        gridPaint.setStrokeWidth(1f * d);

        setupSeries(xPaint, 0xFF38BDF8, 2.2f * d);
        setupSeries(yPaint, 0xFF34D399, 2.2f * d);
        setupSeries(zPaint, 0xFFF59E0B, 2.2f * d);

        textPaint.setColor(0xFFE2E8F0);
        textPaint.setTextSize(11f * d);
        textPaint.setTypeface(android.graphics.Typeface.MONOSPACE);
    }

    private void setupSeries(Paint p, int color, float width) {
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    public void configure(String title, String unitLabel, float expectedMaxAbs) {
        if (!title.equals(this.header)) {
            this.count = 0;
        }
        this.header = title;
        this.unit = unitLabel;
        this.rangeAbs = Math.max(1f, expectedMaxAbs);
        invalidate();
    }

    public void pushSample(float x, float y, float z) {
        if (count < MAX_POINTS) {
            xBuf[count] = x;
            yBuf[count] = y;
            zBuf[count] = z;
            count++;
        } else {
            System.arraycopy(xBuf, 1, xBuf, 0, MAX_POINTS - 1);
            System.arraycopy(yBuf, 1, yBuf, 0, MAX_POINTS - 1);
            System.arraycopy(zBuf, 1, zBuf, 0, MAX_POINTS - 1);
            xBuf[MAX_POINTS - 1] = x;
            yBuf[MAX_POINTS - 1] = y;
            zBuf[MAX_POINTS - 1] = z;
        }
        float peak = Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z)));
        if (peak > rangeAbs) {
            rangeAbs = peak * 1.15f;
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float d = getResources().getDisplayMetrics().density;
        float pad = 12f * d;
        float topPlot = 34f * d;
        float bottomPlot = h - 14f * d;
        float plotH = Math.max(10f, bottomPlot - topPlot);
        float midY = topPlot + plotH * 0.5f;

        cardRect.set(0f, 0f, w, h);
        canvas.drawRoundRect(cardRect, 18f * d, 18f * d, bgPaint);

        // Horizontal reference lines (+max, 0, -max)
        canvas.drawLine(pad, topPlot, w - pad, topPlot, gridPaint);
        canvas.drawLine(pad, midY, w - pad, midY, gridPaint);
        canvas.drawLine(pad, bottomPlot, w - pad, bottomPlot, gridPaint);

        float lx = count > 0 ? xBuf[count - 1] : 0f;
        float ly = count > 0 ? yBuf[count - 1] : 0f;
        float lz = count > 0 ? zBuf[count - 1] : 0f;

        textPaint.setColor(0xFF94A3B8);
        canvas.drawText(header + " (" + unit + ")", pad, 20f * d, textPaint);

        String vals = String.format(java.util.Locale.US, "X:%.2f  Y:%.2f  Z:%.2f", lx, ly, lz);
        textPaint.setColor(Color.WHITE);
        float tw = textPaint.measureText(vals);
        canvas.drawText(vals, Math.max(pad, w - pad - tw), 20f * d, textPaint);

        if (count < 2) return;
        float stepX = (w - 2f * pad) / (MAX_POINTS - 1);
        drawSeries(canvas, xBuf, xPaint, pad, stepX, midY, plotH * 0.46f);
        drawSeries(canvas, yBuf, yPaint, pad, stepX, midY, plotH * 0.46f);
        drawSeries(canvas, zBuf, zPaint, pad, stepX, midY, plotH * 0.46f);
    }

    private void drawSeries(Canvas canvas, float[] buf, Paint paint, float pad, float stepX, float midY, float halfH) {
        linePath.reset();
        int startIdx = MAX_POINTS - count;
        for (int i = 0; i < count; i++) {
            float x = pad + (startIdx + i) * stepX;
            float norm = Math.max(-1f, Math.min(1f, buf[i] / rangeAbs));
            float y = midY - norm * halfH;
            if (i == 0) linePath.moveTo(x, y);
            else linePath.lineTo(x, y);
        }
        canvas.drawPath(linePath, paint);
    }
}
