package dev.anjelojcr.slimdroid.ui.java;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

/**
 * Native Java Canvas real-time multi-series telemetry sparkline chart.
 * Plots live CPU Temp (°C), Battery Temp (°C), and RAM Usage (%) with
 * smooth area gradients, subtle gridlines, and compact numeric legend pills.
 */
public class LiveTelemetryChartView extends View {

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF cardRect = new RectF();
    private final Path linePath = new Path();
    private final Path fillPath = new Path();

    private float[] cpuTempSeries = new float[0];
    private float[] battTempSeries = new float[0];
    private float[] ramPctSeries = new float[0];

    private String cpuLegend = "CPU --°C";
    private String battLegend = "BAT --°C";
    private String ramLegend = "RAM --%";

    public LiveTelemetryChartView(Context context) {
        super(context);
        init();
    }

    public LiveTelemetryChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dp(1));
        borderPaint.setColor(Color.parseColor("#243244"));

        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(dp(1));
        gridPaint.setColor(Color.parseColor("#1D2A3A"));
        gridPaint.setPathEffect(new DashPathEffect(new float[]{dp(4), dp(4)}, 0f));

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(dp(2.2f));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        fillPaint.setStyle(Paint.Style.FILL);

        textPaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        textPaint.setTextSize(sp(10.5f));

        labelPaint.setTypeface(Typeface.MONOSPACE);
        labelPaint.setTextSize(sp(9.5f));
        labelPaint.setColor(Color.parseColor("#64748B"));
    }

    public void setTelemetryData(
            float[] cpuTempC,
            float[] battTempC,
            float[] ramPct,
            String cpuLegend,
            String battLegend,
            String ramLegend
    ) {
        this.cpuTempSeries = cpuTempC != null ? cpuTempC : new float[0];
        this.battTempSeries = battTempC != null ? battTempC : new float[0];
        this.ramPctSeries = ramPct != null ? ramPct : new float[0];
        this.cpuLegend = cpuLegend != null ? cpuLegend : "CPU";
        this.battLegend = battLegend != null ? battLegend : "BAT";
        this.ramLegend = ramLegend != null ? ramLegend : "RAM";
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        int h = resolveSize(dp(172), heightMeasureSpec);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float radius = dp(20);
        cardRect.set(dp(1), dp(1), w - dp(1), h - dp(1));

        bgPaint.setShader(new LinearGradient(
                0f, 0f, w, h,
                Color.parseColor("#0D1522"),
                Color.parseColor("#131E2E"),
                Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(cardRect, radius, radius, bgPaint);
        canvas.drawRoundRect(cardRect, radius, radius, borderPaint);

        // Top legend strip
        float legendY = dp(22);
        drawLegendItem(canvas, dp(16), legendY, Color.parseColor("#38BDF8"), ramLegend);
        drawLegendItem(canvas, w * 0.37f, legendY, Color.parseColor("#F87171"), cpuLegend);
        drawLegendItem(canvas, w * 0.70f, legendY, Color.parseColor("#F59E0B"), battLegend);

        float plotLeft = dp(14);
        float plotRight = w - dp(14);
        float plotTop = dp(38);
        float plotBottom = h - dp(22);
        float plotH = Math.max(1f, plotBottom - plotTop);

        // Horizontal guide lines
        for (int i = 0; i <= 2; i++) {
            float y = plotTop + (plotH * i / 2f);
            canvas.drawLine(plotLeft, y, plotRight, y, gridPaint);
        }

        // Draw series (RAM 0..100%, CPU 20..90C, Battery 20..60C)
        drawSeries(canvas, ramPctSeries, 0f, 100f, Color.parseColor("#38BDF8"), plotLeft, plotTop, plotRight, plotBottom, true);
        drawSeries(canvas, cpuTempSeries, 20f, 90f, Color.parseColor("#F87171"), plotLeft, plotTop, plotRight, plotBottom, false);
        drawSeries(canvas, battTempSeries, 20f, 60f, Color.parseColor("#F59E0B"), plotLeft, plotTop, plotRight, plotBottom, false);

        // Footer scale note
        canvas.drawText("0–100% RAM · 20–90°C CPU · 20–60°C BAT", plotLeft, h - dp(7), labelPaint);
    }

    private void drawLegendItem(Canvas canvas, float x, float y, int color, String label) {
        dotPaint.setColor(color);
        canvas.drawCircle(x + dp(4), y - dp(3.5f), dp(3.5f), dotPaint);
        textPaint.setColor(color);
        canvas.drawText(label, x + dp(12), y, textPaint);
    }

    private void drawSeries(
            Canvas canvas,
            float[] data,
            float minVal,
            float maxVal,
            int color,
            float left,
            float top,
            float right,
            float bottom,
            boolean withFill
    ) {
        if (data == null || data.length < 2) return;
        float plotW = Math.max(1f, right - left);
        float plotH = Math.max(1f, bottom - top);
        float span = Math.max(1f, maxVal - minVal);
        float stepX = plotW / (data.length - 1);

        linePath.reset();
        fillPath.reset();

        float prevX = left;
        float prevY = bottom;
        for (int i = 0; i < data.length; i++) {
            float norm = (data[i] - minVal) / span;
            if (norm < 0f) norm = 0f;
            if (norm > 1f) norm = 1f;
            float x = left + stepX * i;
            float y = bottom - (norm * plotH);
            if (i == 0) {
                linePath.moveTo(x, y);
                if (withFill) {
                    fillPath.moveTo(x, bottom);
                    fillPath.lineTo(x, y);
                }
            } else {
                float midX = (prevX + x) * 0.5f;
                linePath.cubicTo(midX, prevY, midX, y, x, y);
                if (withFill) {
                    fillPath.cubicTo(midX, prevY, midX, y, x, y);
                }
            }
            prevX = x;
            prevY = y;
        }

        if (withFill) {
            fillPath.lineTo(prevX, bottom);
            fillPath.close();
            int topAlpha = Color.argb(66, Color.red(color), Color.green(color), Color.blue(color));
            int botAlpha = Color.argb(0, Color.red(color), Color.green(color), Color.blue(color));
            fillPaint.setShader(new LinearGradient(0f, top, 0f, bottom, topAlpha, botAlpha, Shader.TileMode.CLAMP));
            canvas.drawPath(fillPath, fillPaint);
        }

        linePaint.setColor(color);
        canvas.drawPath(linePath, linePaint);

        // Glowing live endpoint dot
        dotPaint.setColor(Color.argb(90, Color.red(color), Color.green(color), Color.blue(color)));
        canvas.drawCircle(prevX, prevY, dp(5.5f), dotPaint);
        dotPaint.setColor(color);
        canvas.drawCircle(prevX, prevY, dp(3f), dotPaint);
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }
}
