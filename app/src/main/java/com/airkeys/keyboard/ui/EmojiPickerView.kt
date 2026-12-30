package com.airkeys.keyboard.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.airkeys.keyboard.data.EmojiCategory
import com.airkeys.keyboard.data.EmojiRepository
import com.airkeys.keyboard.model.KeyboardPalette

/**
 * Ultra-smooth 8-column Emoji Picker styled like iOS:
 * - Animated category header & bottom bar with sliding pill indicator
 * - Pre-cached RecyclerView pool tuned for 90Hz scrolling on Galaxy A15
 * - ABC toggle on bottom-left & quick Backspace on bottom-right
 */
class EmojiPickerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    var onEmojiSelected: ((String) -> Unit)? = null
    var onBackToKeyboard: (() -> Unit)? = null
    var onBackspaceClick: (() -> Unit)? = null

    private var palette: KeyboardPalette = KeyboardPalette.Light
    private var categories: List<EmojiCategory> = emptyList()
    private var activeCategoryIndex: Int = 0

    private val headerView = TextView(context)
    private val recyclerView = RecyclerView(context)
    private val tabRow = LinearLayout(context)
    private val abcButton = TextView(context)
    private val backspaceButton = BackspaceIconView(context)
    private val emojiAdapter = EmojiGridAdapter()
    private val emojiTypeface = EmojiRepository.getEmojiTypeface(context)
    private val density = resources.displayMetrics.density
    private val bounceInterpolator = OvershootInterpolator(2.1f)
    private val tabViews = mutableListOf<TextView>()

    init {
        orientation = VERTICAL

        headerView.apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            letterSpacing = 0.05f
            setPadding((14 * density).toInt(), (8 * density).toInt(), (14 * density).toInt(), (4 * density).toInt())
        }
        addView(headerView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        recyclerView.apply {
            layoutManager = GridLayoutManager(context, 8)
            adapter = emojiAdapter
            setHasFixedSize(true)
            setItemViewCacheSize(48)
            overScrollMode = OVER_SCROLL_NEVER
            setPadding((6 * density).toInt(), 0, (6 * density).toInt(), 0)
            clipToPadding = false
        }
        addView(recyclerView, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))

        // Bottom control row: ABC | Category icons | Backspace
        tabRow.apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((6 * density).toInt(), (2 * density).toInt(), (6 * density).toInt(), (2 * density).toInt())
        }

        abcButton.apply {
            text = "ABC"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding((8 * density).toInt(), 0, (8 * density).toInt(), 0)
            setOnClickListener { onBackToKeyboard?.invoke() }
        }
        tabRow.addView(abcButton, LayoutParams((46 * density).toInt(), (36 * density).toInt()))

        // Category tab icons added in reloadCategories()
        val tabStripHolder = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
        }
        tabRow.addView(tabStripHolder, LayoutParams(0, (36 * density).toInt(), 1f))
        tabStripHolder.tag = "tabs"

        backspaceButton.setOnClickListener { onBackspaceClick?.invoke() }
        tabRow.addView(backspaceButton, LayoutParams((42 * density).toInt(), (36 * density).toInt()))

        addView(tabRow, LayoutParams(LayoutParams.MATCH_PARENT, (40 * density).toInt()))

        reloadCategories(keepSelection = false)
    }

    fun setPalette(newPalette: KeyboardPalette) {
        palette = newPalette
        setBackgroundColor(palette.background)
        headerView.setTextColor(palette.iconMuted)
        abcButton.setTextColor(palette.textPrimary)
        backspaceButton.setTintColor(palette.textPrimary)
        updateTabHighlights()
    }

    fun reloadCategories(keepSelection: Boolean = true) {
        categories = EmojiRepository.buildCategories(context)
        if (!keepSelection || activeCategoryIndex !in categories.indices) {
            activeCategoryIndex = 0
        }
        val tabHolder = tabRow.findViewWithTag<LinearLayout>("tabs")
        tabHolder.removeAllViews()
        tabViews.clear()

        categories.forEachIndexed { idx, cat ->
            val tv = TextView(context).apply {
                text = cat.icon
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                includeFontPadding = false
                emojiTypeface?.let { typeface = it }
                setOnClickListener {
                    selectCategory(idx)
                }
            }
            tabViews.add(tv)
            tabHolder.addView(tv, LayoutParams(0, (30 * density).toInt(), 1f))
        }
        selectCategory(activeCategoryIndex)
    }

    private fun selectCategory(index: Int) {
        if (categories.isEmpty()) return
        activeCategoryIndex = index.coerceIn(0, categories.lastIndex)
        val cat = categories[activeCategoryIndex]
        headerView.text = cat.label.uppercase()
        emojiAdapter.submit(cat.emojis)
        recyclerView.scrollToPosition(0)
        updateTabHighlights()
    }

    private fun updateTabHighlights() {
        tabViews.forEachIndexed { idx, tv ->
            val selected = idx == activeCategoryIndex
            tv.alpha = if (selected) 1f else 0.55f
            if (selected) {
                val bg = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = 15 * density
                    setColor(palette.emojiTabSelectedBg)
                }
                tv.background = bg
            } else {
                tv.background = null
            }
        }
    }

    private inner class EmojiGridAdapter : RecyclerView.Adapter<EmojiGridAdapter.VH>() {

        private var items: List<String> = emptyList()

        @SuppressLint("NotifyDataSetChanged")
        fun submit(newItems: List<String>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val tv = TextView(parent.context).apply {
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
                includeFontPadding = false
                emojiTypeface?.let { typeface = it }
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    (44 * density).toInt()
                )
            }
            return VH(tv)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val emoji = items[position]
            holder.tv.text = emoji
            holder.tv.setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN ->
                        v.animate().scaleX(0.76f).scaleY(0.76f).setDuration(65L).start()
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(150L)
                            .setInterpolator(bounceInterpolator)
                            .start()
                }
                false
            }
            holder.tv.setOnClickListener {
                onEmojiSelected?.invoke(emoji)
            }
        }

        override fun getItemCount(): Int = items.size

        inner class VH(val tv: TextView) : RecyclerView.ViewHolder(tv)
    }

    private class BackspaceIconView(context: Context) : View(context) {
        private val density = resources.displayMetrics.density
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.7f * density
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val path = Path()

        fun setTintColor(color: Int) {
            strokePaint.color = color
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            val cx = width / 2f
            val cy = height / 2f
            val w = 10f * density
            val h = 6.5f * density
            path.reset()
            path.moveTo(cx - w, cy)
            path.lineTo(cx - w * 0.45f, cy - h)
            path.lineTo(cx + w * 0.9f, cy - h)
            path.quadTo(cx + w * 1.05f, cy - h, cx + w * 1.05f, cy - h * 0.75f)
            path.lineTo(cx + w * 1.05f, cy + h * 0.75f)
            path.quadTo(cx + w * 1.05f, cy + h, cx + w * 0.9f, cy + h)
            path.lineTo(cx - w * 0.45f, cy + h)
            path.close()
            canvas.drawPath(path, strokePaint)

            val xCenter = cx + w * 0.25f
            val xs = 2.8f * density
            canvas.drawLine(xCenter - xs, cy - xs, xCenter + xs, cy + xs, strokePaint)
            canvas.drawLine(xCenter + xs, cy - xs, xCenter - xs, cy + xs, strokePaint)
        }
    }
}
