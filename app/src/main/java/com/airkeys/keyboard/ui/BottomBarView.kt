package com.airkeys.keyboard.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.airkeys.keyboard.model.KeyboardPalette

/**
 * Clean bottom utility bar matching the Apple keyboard chin:
 * Globe (switch input method) on left, Microphone (voice input) on right.
 */
class BottomBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onGlobeClick: (() -> Unit)? = null
    var onMicClick: (() -> Unit)? = null

    private var palette: KeyboardPalette = KeyboardPalette.Light
    private var globePressed = false
    private var micPressed = false

    private val density = resources.displayMetrics.density
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.65f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val pressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val ovalRect = RectF()
    private val zoneWidth = 68f * density

    fun setPalette(newPalette: KeyboardPalette) {
        palette = newPalette
        setBackgroundColor(palette.background)
        invalidate()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val contentBottom = height - paddingBottom
        val insideY = event.y >= 0 && event.y <= contentBottom + 4f * density

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (insideY && x <= zoneWidth) {
                    globePressed = true
                    invalidate()
                    return true
                } else if (insideY && x >= width - zoneWidth) {
                    micPressed = true
                    invalidate()
                    return true
                }
            }
            MotionEvent.ACTION_UP -> {
                if (globePressed && insideY && x <= zoneWidth) {
                    onGlobeClick?.invoke()
                } else if (micPressed && insideY && x >= width - zoneWidth) {
                    onMicClick?.invoke()
                }
                globePressed = false
                micPressed = false
                invalidate()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                globePressed = false
                micPressed = false
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        val usableH = (height - paddingTop - paddingBottom).toFloat()
        val cy = paddingTop + usableH / 2f
        val globeCx = 32f * density
        val micCx = width - 32f * density

        pressPaint.color = if (palette.isDark) 0x33FFFFFF else 0x22000000
        strokePaint.color = palette.iconMuted

        // Globe button
        if (globePressed) {
            canvas.drawCircle(globeCx, cy, 20f * density, pressPaint)
        }
        drawGlobeIcon(canvas, globeCx, cy, 11.5f * density)

        // Microphone button
        if (micPressed) {
            canvas.drawCircle(micCx, cy, 20f * density, pressPaint)
        }
        drawMicIcon(canvas, micCx, cy, 10.5f * density)
    }

    private fun drawGlobeIcon(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        canvas.drawCircle(cx, cy, r, strokePaint)
        ovalRect.set(cx - r * 0.48f, cy - r, cx + r * 0.48f, cy + r)
        canvas.drawOval(ovalRect, strokePaint)
        canvas.drawLine(cx - r, cy, cx + r, cy, strokePaint)
        canvas.drawLine(cx - r * 0.86f, cy - r * 0.48f, cx + r * 0.86f, cy - r * 0.48f, strokePaint)
        canvas.drawLine(cx - r * 0.86f, cy + r * 0.48f, cx + r * 0.86f, cy + r * 0.48f, strokePaint)
    }

    private fun drawMicIcon(canvas: Canvas, cx: Float, cy: Float, s: Float) {
        // Capsule
        ovalRect.set(cx - s * 0.36f, cy - s * 1.0f, cx + s * 0.36f, cy + s * 0.25f)
        canvas.drawRoundRect(ovalRect, s * 0.36f, s * 0.36f, strokePaint)
        // Cradle arc
        ovalRect.set(cx - s * 0.68f, cy - s * 0.35f, cx + s * 0.68f, cy + s * 0.62f)
        canvas.drawArc(ovalRect, 0f, 180f, false, strokePaint)
        // Stem + foot
        canvas.drawLine(cx, cy + s * 0.62f, cx, cy + s * 1.02f, strokePaint)
        canvas.drawLine(cx - s * 0.42f, cy + s * 1.02f, cx + s * 0.42f, cy + s * 1.02f, strokePaint)
    }
}
