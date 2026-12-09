package dev.anjelojcr.slimdroid.ui.java;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;

/**
 * Hardware-accelerated Java Canvas Color Picker with circular 5x pixel magnifier loupe,
 * crosshair reticle, and live pixel coordinate + HEX readout.
 */
public class ColorPickerLoupeView extends View {

    public interface OnColorPickedListener {
        void onColorPicked(int colorInt, int bitmapX, int bitmapY);
    }

    private @Nullable Bitmap bitmap;
    private @Nullable OnColorPickedListener listener;

    private final RectF imageDstRect = new RectF();
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint loupePixelPaint = new Paint();
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint reticleDarkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint reticleLightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pillBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pillTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint();
    private final Path loupeClipPath = new Path();
    private final Matrix loupeMatrix = new Matrix();

    private float touchX = -1f;
    private float touchY = -1f;
    private boolean touching = false;
    private int pickedColor = Color.TRANSPARENT;
    private int pickedBmpX = 0;
    private int pickedBmpY = 0;

    public ColorPickerLoupeView(Context context) {
        super(context);
        init();
    }

    public ColorPickerLoupeView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public ColorPickerLoupeView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float d = getResources().getDisplayMetrics().density;
        loupePixelPaint.setFilterBitmap(false);
        loupePixelPaint.setAntiAlias(false);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(3f * d);
        borderPaint.setColor(Color.WHITE);

        reticleDarkPaint.setStyle(Paint.Style.STROKE);
        reticleDarkPaint.setStrokeWidth(2.4f * d);
        reticleDarkPaint.setColor(Color.argb(220, 15, 23, 42));

        reticleLightPaint.setStyle(Paint.Style.STROKE);
        reticleLightPaint.setStrokeWidth(1.4f * d);
        reticleLightPaint.setColor(Color.WHITE);

        pillBgPaint.setStyle(Paint.Style.FILL);
        pillBgPaint.setColor(Color.argb(230, 10, 16, 28));

        pillTextPaint.setColor(Color.WHITE);
        pillTextPaint.setTextSize(11f * d);
        pillTextPaint.setFakeBoldText(true);
        pillTextPaint.setTextAlign(Paint.Align.CENTER);

        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1f);
        gridPaint.setColor(Color.argb(65, 255, 255, 255));
    }

    public void setImageBitmap(@Nullable Bitmap bmp) {
        this.bitmap = bmp;
        computeImageRect();
        if (bmp != null && !bmp.isRecycled()) {
            pickedBmpX = bmp.getWidth() / 2;
            pickedBmpY = bmp.getHeight() / 2;
            pickedColor = bmp.getPixel(pickedBmpX, pickedBmpY);
            touchX = imageDstRect.centerX();
            touchY = imageDstRect.centerY();
            if (listener != null) {
                listener.onColorPicked(pickedColor, pickedBmpX, pickedBmpY);
            }
        }
        invalidate();
    }

    public void setOnColorPickedListener(@Nullable OnColorPickedListener l) {
        this.listener = l;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        computeImageRect();
        if (bitmap != null && !bitmap.isRecycled() && touchX < 0f) {
            touchX = imageDstRect.centerX();
            touchY = imageDstRect.centerY();
        }
    }

    private void computeImageRect() {
        int vw = getWidth();
        int vh = getHeight();
        if (bitmap == null || bitmap.isRecycled() || vw <= 0 || vh <= 0) {
            imageDstRect.setEmpty();
            return;
        }
        float bw = bitmap.getWidth();
        float bh = bitmap.getHeight();
        float scale = Math.min(vw / bw, vh / bh);
        float dw = bw * scale;
        float dh = bh * scale;
        float left = (vw - dw) * 0.5f;
        float top = (vh - dh) * 0.5f;
        imageDstRect.set(left, top, left + dw, top + dh);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (bitmap == null || bitmap.isRecycled() || imageDstRect.isEmpty()) {
            return false;
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                touching = true;
                sampleAt(event.getX(), event.getY());
                return true;
            case MotionEvent.ACTION_MOVE:
                sampleAt(event.getX(), event.getY());
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                touching = false;
                getParent().requestDisallowInterceptTouchEvent(false);
                invalidate();
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    private void sampleAt(float x, float y) {
        if (bitmap == null || bitmap.isRecycled() || imageDstRect.isEmpty()) return;
        float cx = Math.max(imageDstRect.left, Math.min(x, imageDstRect.right));
        float cy = Math.max(imageDstRect.top, Math.min(y, imageDstRect.bottom));
        touchX = cx;
        touchY = cy;

        float normX = (cx - imageDstRect.left) / Math.max(1f, imageDstRect.width());
        float normY = (cy - imageDstRect.top) / Math.max(1f, imageDstRect.height());
        int bx = Math.max(0, Math.min((int) (normX * bitmap.getWidth()), bitmap.getWidth() - 1));
        int by = Math.max(0, Math.min((int) (normY * bitmap.getHeight()), bitmap.getHeight() - 1));

        pickedBmpX = bx;
        pickedBmpY = by;
        pickedColor = bitmap.getPixel(bx, by);
        if (listener != null) {
            listener.onColorPicked(pickedColor, bx, by);
        }
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (bitmap == null || bitmap.isRecycled() || imageDstRect.isEmpty()) {
            return;
        }
        float d = getResources().getDisplayMetrics().density;
        canvas.drawBitmap(bitmap, null, imageDstRect, bitmapPaint);

        if (touchX >= 0f && touchY >= 0f) {
            float r = 11f * d;
            canvas.drawCircle(touchX, touchY, r, reticleDarkPaint);
            canvas.drawCircle(touchX, touchY, r - 1.5f * d, reticleLightPaint);
            canvas.drawLine(touchX - r - 6f * d, touchY, touchX - r, touchY, reticleLightPaint);
            canvas.drawLine(touchX + r, touchY, touchX + r + 6f * d, touchY, reticleLightPaint);
            canvas.drawLine(touchX, touchY - r - 6f * d, touchX, touchY - r, reticleLightPaint);
            canvas.drawLine(touchX, touchY + r, touchX, touchY + r + 6f * d, reticleLightPaint);

            if (touching) {
                drawLoupe(canvas, d);
            }
        }
    }

    private void drawLoupe(Canvas canvas, float d) {
        if (bitmap == null || bitmap.isRecycled()) return;
        float radius = 52f * d;
        float offsetY = 78f * d;
        float lx = Math.max(radius + 8f * d, Math.min(touchX, getWidth() - radius - 8f * d));
        float ly = touchY - offsetY;
        if (ly - radius < 8f * d) {
            ly = touchY + offsetY;
        }

        // Clip circle & draw zoomed pixels (9x magnification)
        float zoom = 9f;
        canvas.save();
        loupeClipPath.reset();
        loupeClipPath.addCircle(lx, ly, radius, Path.Direction.CW);
        canvas.clipPath(loupeClipPath);
        canvas.drawColor(Color.BLACK);

        loupeMatrix.reset();
        loupeMatrix.postTranslate(-pickedBmpX - 0.5f, -pickedBmpY - 0.5f);
        loupeMatrix.postScale(zoom, zoom);
        loupeMatrix.postTranslate(lx, ly);
        canvas.drawBitmap(bitmap, loupeMatrix, loupePixelPaint);

        // Center pixel highlight square
        float halfCell = zoom * 0.5f;
        canvas.drawRect(lx - halfCell, ly - halfCell, lx + halfCell, ly + halfCell, reticleDarkPaint);
        canvas.drawRect(lx - halfCell + 1f, ly - halfCell + 1f, lx + halfCell - 1f, ly + halfCell - 1f, reticleLightPaint);
        canvas.restore();

        // Outer ring tinted with picked color
        borderPaint.setColor(pickedColor | 0xFF000000);
        borderPaint.setStrokeWidth(5f * d);
        canvas.drawCircle(lx, ly, radius, borderPaint);
        borderPaint.setColor(Color.WHITE);
        borderPaint.setStrokeWidth(2f * d);
        canvas.drawCircle(lx, ly, radius + 2.5f * d, borderPaint);

        // HEX pill label
        String hex = String.format(Locale.US, "#%06X", (pickedColor & 0xFFFFFF));
        float pillW = 68f * d;
        float pillH = 20f * d;
        RectF pill = new RectF(lx - pillW * 0.5f, ly + radius - pillH * 0.7f, lx + pillW * 0.5f, ly + radius + pillH * 0.3f);
        canvas.drawRoundRect(pill, 10f * d, 10f * d, pillBgPaint);
        canvas.drawText(hex, lx, pill.centerY() + 4f * d, pillTextPaint);
    }
}
