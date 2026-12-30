package com.airkeys.keyboard.ui

import android.content.Context
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.animation.OvershootInterpolator
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import com.airkeys.keyboard.data.EmojiRepository
import com.airkeys.keyboard.model.KeyboardPalette

/**
 * Top quick-access emoji strip inspired directly by the iOS keyboard layout.
 * Reuses child TextViews smoothly with crisp spring bounce on tap.
 */
class EmojiStripView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : HorizontalScrollView(context, attrs, defStyleAttr) {

    var onEmojiClicked: ((String) -> Unit)? = null

    private val container = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val bounceInterpolator = OvershootInterpolator(2.2f)
    private var emojiTypeface = EmojiRepository.getEmojiTypeface(context)
    private var currentEmojis: List<String> = emptyList()

    init {
        isHorizontalScrollBarEnabled = false
        overScrollMode = OVER_SCROLL_NEVER
        isFillViewport = true
        addView(container, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT))
    }

    fun setPalette(palette: KeyboardPalette) {
        setBackgroundColor(palette.background)
    }

    fun setEmojis(emojis: List<String>) {
        if (emojis == currentEmojis && container.childCount > 0) return
        currentEmojis = emojis
        val dm = resources.displayMetrics
        val minCellW = (dm.widthPixels / 9f).toInt()
        val padH = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 4f, dm).toInt()

        container.removeAllViews()
        for (emoji in emojis) {
            val tv = TextView(context).apply {
                text = emoji
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 25.5f)
                includeFontPadding = false
                minWidth = minCellW
                setPadding(padH, 0, padH, 0)
                emojiTypeface?.let { typeface = it }
                setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            v.animate().scaleX(0.80f).scaleY(0.80f).setDuration(70L).start()
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            v.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(160L)
                                .setInterpolator(bounceInterpolator)
                                .start()
                        }
                    }
                    false
                }
                setOnClickListener {
                    onEmojiClicked?.invoke(emoji)
                }
            }
            container.addView(
                tv,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.MATCH_PARENT
                )
            )
        }
        scrollTo(0, 0)
    }
}
