package com.airkeys.keyboard.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import android.view.animation.DecelerateInterpolator
import com.airkeys.keyboard.model.KeyboardPalette

/**
 * Renders crisp iOS-style floating key callout balloons and long-press alternate
 * character bars directly in the transparent top headroom of the IME frame.
 * Zero PopupWindow IPC overhead — rock-solid 90Hz responsiveness.
 */
class KeyOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var palette: KeyboardPalette = KeyboardPalette.Light

    // Callout bubble state
    private var showCallout = false
    private var calloutLabel = ""
    private var calloutAlpha = 0f
    private val keyAnchorRect = RectF()
    private val bubbleRect = RectF()
    private val neckPath = Path()
    private val shadowPath = Path()

    // Long-press alternates state
    private var alternates: List<String> = emptyList()
    private var selectedAltIndex: Int = 0
    private var altPanelRect = RectF()
    private val altCellRects = mutableListOf<RectF>()
    private var showAlternates = false

    private var fadeAnimator: ValueAnimator? = null

    private val density = resources.displayMetrics.density
    private val bubbleCorner = 10f * density
    private val bubbleGap = 6f * density
    private val altCellWidth = 38f * density
    private val altHeight = 46f * density

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.8f * density
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(42, 0, 0, 0)
    }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }

    private val calloutTextSize = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_SP, 32f, resources.displayMetrics
    )
    private val altTextSize = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_SP, 22f, resources.displayMetrics
    )

    fun setPalette(newPalette: KeyboardPalette) {
        palette = newPalette
        invalidate()
    }

    fun showKeyPreview(label: String, anchorInOverlay: RectF) {
        fadeAnimator?.cancel()
        showAlternates = false
        calloutLabel = label
        keyAnchorRect.set(anchorInOverlay)
        calloutAlpha = 1f
        showCallout = true
        invalidate()
    }

    fun dismissKeyPreview() {
        if (!showCallout && !showAlternates) return
        if (showAlternates) {
            showAlternates = false
            alternates = emptyList()
            invalidate()
            return
        }
        fadeAnimator?.cancel()
        fadeAnimator = ValueAnimator.ofFloat(calloutAlpha, 0f).apply {
            startDelay = 35L
            duration = 75L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                calloutAlpha = anim.animatedValue as Float
                if (calloutAlpha <= 0.01f) {
                    showCallout = false
                }
                invalidate()
            }
            start()
        }
    }

    fun showAlternatesBar(options: List<String>, anchorInOverlay: RectF, initialIndex: Int) {
        if (options.isEmpty()) return
        fadeAnimator?.cancel()
        showCallout = false
        showAlternates = true
        alternates = options
        keyAnchorRect.set(anchorInOverlay)
        selectedAltIndex = initialIndex.coerceIn(0, options.lastIndex)

        val padH = 6f * density
        val maxWidth = width - 12f * density
        val desiredWidth = options.size * altCellWidth + padH * 2f
        val panelWidth = desiredWidth.coerceAtMost(maxWidth)
        val cellW = (panelWidth - padH * 2f) / options.size

        var left = anchorInOverlay.centerX() - panelWidth / 2f
        if (left < 6f * density) left = 6f * density
        if (left + panelWidth > width - 6f * density) left = width - 6f * density - panelWidth

        val bottom = anchorInOverlay.top - 8f * density
        val top = (bottom - altHeight).coerceAtLeast(4f * density)
        altPanelRect.set(left, top, left + panelWidth, bottom)

        altCellRects.clear()
        for (i in options.indices) {
            val cLeft = left + padH + i * cellW
            altCellRects.add(RectF(cLeft, top + 4f * density, cLeft + cellW, bottom - 4f * density))
        }
        invalidate()
    }

    fun updateAlternatesSelection(xInOverlay: Float): String? {
        if (!showAlternates || altCellRects.isEmpty()) return null
        val newIndex = altCellRects.indexOfFirst { xInOverlay <= it.right }
            .let { if (it == -1) altCellRects.lastIndex else it }
            .coerceIn(0, alternates.lastIndex)
        if (newIndex != selectedAltIndex) {
            selectedAltIndex = newIndex
            invalidate()
        }
        return alternates[selectedAltIndex]
    }

    fun getSelectedAlternate(): String? {
        if (!showAlternates || alternates.isEmpty()) return null
        return alternates[selectedAltIndex.coerceIn(0, alternates.lastIndex)]
    }

    fun clearAll() {
        fadeAnimator?.cancel()
        showCallout = false
        showAlternates = false
        alternates = emptyList()
        calloutAlpha = 0f
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (showAlternates && alternates.isNotEmpty()) {
            drawAlternates(canvas)
        } else if (showCallout && calloutAlpha > 0f) {
            drawCallout(canvas)
        }
    }

    private fun drawCallout(canvas: Canvas) {
        val alphaInt = (calloutAlpha * 255).toInt().coerceIn(0, 255)
        val extraW = (keyAnchorRect.width() * 0.48f).coerceAtLeast(14f * density)
        val bubbleW = keyAnchorRect.width() + extraW
        val bubbleH = (keyAnchorRect.height() * 1.15f).coerceAtLeast(50f * density)

        var bLeft = keyAnchorRect.centerX() - bubbleW / 2f
        if (bLeft < 3f * density) bLeft = 3f * density
        if (bLeft + bubbleW > width - 3f * density) bLeft = width - 3f * density - bubbleW

        val bBottom = keyAnchorRect.top - bubbleGap
        val bTop = (bBottom - bubbleH).coerceAtLeast(2f * density)
        bubbleRect.set(bLeft, bTop, bLeft + bubbleW, bBottom)

        // Smooth neck connecting balloon bottom to pressed key top
        neckPath.reset()
        val topJoinLeft = bubbleRect.left + bubbleCorner * 0.35f
        val topJoinRight = bubbleRect.right - bubbleCorner * 0.35f
        val keyJoinLeft = keyAnchorRect.left
        val keyJoinRight = keyAnchorRect.right
        neckPath.moveTo(topJoinLeft, bubbleRect.bottom - 3f * density)
        neckPath.quadTo(
            keyJoinLeft, bubbleRect.bottom + bubbleGap * 0.4f,
            keyJoinLeft, keyAnchorRect.top + 6f * density
        )
        neckPath.lineTo(keyJoinRight, keyAnchorRect.top + 6f * density)
        neckPath.quadTo(
            keyJoinRight, bubbleRect.bottom + bubbleGap * 0.4f,
            topJoinRight, bubbleRect.bottom - 3f * density
        )
        neckPath.close()

        // Subtle elevation shadow
        shadowPath.reset()
        shadowPath.addRoundRect(
            bubbleRect.left, bubbleRect.top + 2f * density,
            bubbleRect.right, bubbleRect.bottom + 2f * density,
            bubbleCorner, bubbleCorner, Path.Direction.CW
        )
        shadowPaint.alpha = (42 * calloutAlpha).toInt()
        canvas.drawPath(shadowPath, shadowPaint)

        fillPaint.color = palette.popupBackground
        fillPaint.alpha = alphaInt
        strokePaint.color = palette.popupStroke
        strokePaint.alpha = alphaInt

        canvas.drawPath(neckPath, fillPaint)
        canvas.drawRoundRect(bubbleRect, bubbleCorner, bubbleCorner, fillPaint)
        canvas.drawRoundRect(bubbleRect, bubbleCorner, bubbleCorner, strokePaint)

        textPaint.color = palette.textPrimary
        textPaint.alpha = alphaInt
        textPaint.textSize = calloutTextSize
        val textY = bubbleRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(calloutLabel, bubbleRect.centerX(), textY, textPaint)
    }

    private fun drawAlternates(canvas: Canvas) {
        val radius = 10f * density

        // Elevation shadow
        shadowPaint.alpha = 52
        canvas.drawRoundRect(
            altPanelRect.left, altPanelRect.top + 2.5f * density,
            altPanelRect.right, altPanelRect.bottom + 3f * density,
            radius, radius, shadowPaint
        )

        fillPaint.color = palette.popupBackground
        fillPaint.alpha = 255
        strokePaint.color = palette.popupStroke
        strokePaint.alpha = 255
        canvas.drawRoundRect(altPanelRect, radius, radius, fillPaint)
        canvas.drawRoundRect(altPanelRect, radius, radius, strokePaint)

        highlightPaint.color = palette.popupHighlight
        textPaint.textSize = altTextSize

        for (i in alternates.indices) {
            val rect = altCellRects[i]
            val selected = i == selectedAltIndex
            if (selected) {
                canvas.drawRoundRect(rect, 7f * density, 7f * density, highlightPaint)
                textPaint.color = Color.WHITE
            } else {
                textPaint.color = palette.textPrimary
            }
            val textY = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(alternates[i], rect.centerX(), textY, textPaint)
        }
    }

    override fun onDetachedFromWindow() {
        fadeAnimator?.cancel()
        super.onDetachedFromWindow()
    }
}
