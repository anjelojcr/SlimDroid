package dev.anjelojcr.slimdroid.ui.java;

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

/**
 * Native Java Canvas View rendering a sleek cyber-terminal console header card
 * with window control dots, privilege status badge, and monospace session prompt.
 */
public class ShellConsoleHeaderView extends View {

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgeBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgeTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint promptPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF cardRect = new RectF();
    private final RectF badgeRect = new RectF();

    private String engineLabel = "SHIZUKU / ROOT";
    private String sessionLine = "droidforge@android:/ $ ready";
    private boolean privileged = true;

    public ShellConsoleHeaderView(Context context) {
        super(context);
        init();
    }

    public ShellConsoleHeaderView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dp(1));
        borderPaint.setColor(Color.parseColor("#2A3B52"));

        titlePaint.setColor(Color.parseColor("#94A3B8"));
        titlePaint.setTypeface(Typeface.MONOSPACE);

        badgeTextPaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        badgeTextPaint.setTextAlign(Paint.Align.CENTER);

        promptPaint.setColor(Color.parseColor("#38BDF8"));
        promptPaint.setTypeface(Typeface.MONOSPACE);
    }

    public void setStatus(String engineLabel, String sessionLine, boolean privileged) {
        this.engineLabel = engineLabel != null ? engineLabel : "SHELL";
        this.sessionLine = sessionLine != null ? sessionLine : "";
        this.privileged = privileged;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desired = dp(78);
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

        float radius = dp(18);
        cardRect.set(dp(1), dp(1), w - dp(1), h - dp(1));

        LinearGradient bg = new LinearGradient(
                0f, 0f, w, h,
                Color.parseColor("#0A101B"),
                Color.parseColor("#131F31"),
                Shader.TileMode.CLAMP
        );
        bgPaint.setShader(bg);
        canvas.drawRoundRect(cardRect, radius, radius, bgPaint);
        canvas.drawRoundRect(cardRect, radius, radius, borderPaint);

        // Terminal window control dots
        float dotY = dp(20);
        float dotR = dp(4);
        dotPaint.setColor(Color.parseColor("#EF4444"));
        canvas.drawCircle(dp(18), dotY, dotR, dotPaint);
        dotPaint.setColor(Color.parseColor("#F59E0B"));
        canvas.drawCircle(dp(32), dotY, dotR, dotPaint);
        dotPaint.setColor(Color.parseColor("#22C55E"));
        canvas.drawCircle(dp(46), dotY, dotR, dotPaint);

        // Title
        titlePaint.setTextSize(sp(11));
        canvas.drawText("tty://droidforge-shell", dp(62), dotY + dp(4), titlePaint);

        // Privilege badge on top-right
        badgeTextPaint.setTextSize(sp(10));
        float textW = badgeTextPaint.measureText(engineLabel);
        float bPad = dp(10);
        float bRight = w - dp(14);
        float bLeft = bRight - textW - bPad * 2f;
        badgeRect.set(bLeft, dp(10), bRight, dp(30));

        badgeBgPaint.setColor(privileged ? Color.parseColor("#16342A") : Color.parseColor("#3B2614"));
        badgeTextPaint.setColor(privileged ? Color.parseColor("#34D399") : Color.parseColor("#FBBF24"));
        canvas.drawRoundRect(badgeRect, dp(10), dp(10), badgeBgPaint);
        canvas.drawText(engineLabel, badgeRect.centerX(), badgeRect.centerY() + dp(3), badgeTextPaint);

        // Active prompt line
        promptPaint.setTextSize(sp(12));
        promptPaint.setColor(privileged ? Color.parseColor("#38BDF8") : Color.parseColor("#F59E0B"));
        canvas.drawText(sessionLine, dp(16), h - dp(16), promptLinePaintClamp(sessionLine, w - dp(32)));
    }

    private Paint promptLinePaintClamp(String text, float maxW) {
        if (promptPaint.measureText(text) > maxW && text.length() > 8) {
            promptPaint.setTextSize(sp(10));
        }
        return promptPaint;
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private float sp(int v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }
}
