package com.airkeys.keyboard.service

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.RectF
import android.graphics.drawable.ColorDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.text.InputType
import android.util.TypedValue
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.animation.PathInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.airkeys.keyboard.R
import com.airkeys.keyboard.data.EmojiRepository
import com.airkeys.keyboard.model.KeyAction
import com.airkeys.keyboard.model.KeyboardLayer
import com.airkeys.keyboard.model.KeyboardPalette
import com.airkeys.keyboard.model.ShiftState
import com.airkeys.keyboard.ui.BottomBarView
import com.airkeys.keyboard.ui.EmojiPickerView
import com.airkeys.keyboard.ui.EmojiStripView
import com.airkeys.keyboard.ui.KeyOverlayView
import com.airkeys.keyboard.ui.KeyboardCanvasView
import com.airkeys.keyboard.util.FeedbackManager
import com.airkeys.keyboard.util.PrefsManager
import java.text.BreakIterator

class AirKeysImeService : InputMethodService(),
    SharedPreferences.OnSharedPreferenceChangeListener {

    private lateinit var prefs: PrefsManager
    private lateinit var feedback: FeedbackManager

    private lateinit var rootView: View
    private lateinit var keyboardPanel: LinearLayout
    private lateinit var emojiStripView: EmojiStripView
    private lateinit var keyboardCanvasView: KeyboardCanvasView
    private lateinit var emojiPickerView: EmojiPickerView
    private lateinit var bottomBarView: BottomBarView
    private lateinit var keyOverlayView: KeyOverlayView

    private var currentPalette: KeyboardPalette = KeyboardPalette.Light
    private var emojiModeVisible = false
    private var lastShiftTapTime = 0L
    private var lastSpaceTapTime = 0L
    private var currentImeAction = EditorInfo.IME_ACTION_NONE
    private var currentInputType = 0

    private val iosEase = PathInterpolator(0.2f, 0f, 0f, 1f)
    private val tmpLocation = IntArray(2)
    private val overlayLocation = IntArray(2)

    override fun onCreate() {
        super.onCreate()
        prefs = PrefsManager(this)
        feedback = FeedbackManager(this, prefs)
        prefs.prefs.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onCreateInputView(): View {
        // Keep IME window background transparent so the floating key callout popup headroom is see-through
        window?.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        rootView = LayoutInflater.from(this).inflate(R.layout.keyboard_root, null)
        keyboardPanel = rootView.findViewById(R.id.keyboardPanel)
        emojiStripView = rootView.findViewById(R.id.emojiStripView)
        keyboardCanvasView = rootView.findViewById(R.id.keyboardCanvasView)
        emojiPickerView = rootView.findViewById(R.id.emojiPickerView)
        bottomBarView = rootView.findViewById(R.id.bottomBarView)
        keyOverlayView = rootView.findViewById(R.id.keyOverlayView)

        setupInsets()
        setupListeners()
        applyThemeAndPrefs()
        refreshQuickEmojis()

        return rootView
    }

    private fun setupInsets() {
        val baseBottomBarHeight = dp(46)
        ViewCompat.setOnApplyWindowInsetsListener(keyboardPanel) { _, insets ->
            val navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            val lp = bottomBarView.layoutParams
            lp.height = baseBottomBarHeight + navBottom
            bottomBarView.layoutParams = lp
            bottomBarView.setPadding(0, 0, 0, navBottom)
            insets
        }
    }

    private fun setupListeners() {
        emojiStripView.onEmojiClicked = { emoji ->
            commitEmoji(emoji)
        }

        emojiPickerView.onEmojiSelected = { emoji ->
            commitEmoji(emoji)
        }

        emojiPickerView.onBackToKeyboard = {
            feedback.performKeyTap(emojiPickerView)
            setEmojiMode(false)
        }

        emojiPickerView.onBackspaceClick = {
            feedback.performKeyTap(emojiPickerView, AudioManager.FX_KEYPRESS_DELETE)
            handleBackspace()
        }

        bottomBarView.onGlobeClick = {
            feedback.performKeyTap(bottomBarView)
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        }

        bottomBarView.onMicClick = {
            feedback.performKeyTap(bottomBarView)
            launchVoiceTyping()
        }

        keyboardCanvasView.listener = object : KeyboardCanvasView.Listener {
            override fun onKeyAction(action: KeyAction, resolvedText: String?) {
                handleKeyAction(action, resolvedText)
            }

            override fun onKeyDownFeedback(action: KeyAction) {
                val sound = when (action) {
                    is KeyAction.Backspace -> AudioManager.FX_KEYPRESS_DELETE
                    is KeyAction.Space -> AudioManager.FX_KEYPRESS_SPACEBAR
                    is KeyAction.Enter -> AudioManager.FX_KEYPRESS_RETURN
                    else -> AudioManager.FX_KEYPRESS_STANDARD
                }
                feedback.performKeyTap(keyboardCanvasView, sound)
            }

            override fun onCursorMove(deltaSteps: Int) {
                val ic = currentInputConnection ?: return
                val keyCode = if (deltaSteps < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
                val repeats = kotlin.math.abs(deltaSteps).coerceAtMost(8)
                repeat(repeats) {
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
                }
            }

            override fun onCursorTick() {
                feedback.performCursorTick(keyboardCanvasView)
            }

            override fun onShowPreview(label: String, anchorInSelf: RectF) {
                keyOverlayView.showKeyPreview(label, toOverlayRect(anchorInSelf))
            }

            override fun onDismissPreview() {
                keyOverlayView.dismissKeyPreview()
            }

            override fun onShowAlternates(options: List<String>, anchorInSelf: RectF, initialIndex: Int) {
                keyOverlayView.showAlternatesBar(options, toOverlayRect(anchorInSelf), initialIndex)
            }

            override fun onUpdateAlternate(xInSelf: Float) {
                keyboardCanvasView.getLocationInWindow(tmpLocation)
                keyOverlayView.getLocationInWindow(overlayLocation)
                val xInOverlay = xInSelf + (tmpLocation[0] - overlayLocation[0])
                keyOverlayView.updateAlternatesSelection(xInOverlay)
            }

            override fun onCommitAlternate(): Boolean {
                val selected = keyOverlayView.getSelectedAlternate() ?: return false
                currentInputConnection?.commitText(selected, 1)
                if (keyboardCanvasView.getShiftState() == ShiftState.SINGLE) {
                    keyboardCanvasView.setShiftState(ShiftState.OFF)
                }
                return true
            }

            override fun popupsEnabled(): Boolean = prefs.popupsEnabled
        }
    }

    private fun toOverlayRect(rectInCanvas: RectF): RectF {
        keyboardCanvasView.getLocationInWindow(tmpLocation)
        keyOverlayView.getLocationInWindow(overlayLocation)
        val dx = (tmpLocation[0] - overlayLocation[0]).toFloat()
        val dy = (tmpLocation[1] - overlayLocation[1]).toFloat()
        return RectF(
            rectInCanvas.left + dx,
            rectInCanvas.top + dy,
            rectInCanvas.right + dx,
            rectInCanvas.bottom + dy
        )
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        if (!::keyboardPanel.isInitialized) return
        val panelTop = if (keyboardPanel.top > 0) keyboardPanel.top else dp(62)
        outInsets.contentTopInsets = panelTop
        outInsets.visibleTopInsets = panelTop
        outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_CONTENT
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (!::keyboardCanvasView.isInitialized) return

        currentInputType = info?.inputType ?: 0
        currentImeAction = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        val noEnterAction = ((info?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0

        val enterLabel = if (noEnterAction) {
            "return"
        } else {
            when (currentImeAction) {
                EditorInfo.IME_ACTION_SEARCH -> "search"
                EditorInfo.IME_ACTION_SEND -> "send"
                EditorInfo.IME_ACTION_GO -> "go"
                EditorInfo.IME_ACTION_NEXT -> "next"
                EditorInfo.IME_ACTION_DONE -> "done"
                else -> "return"
            }
        }
        keyboardCanvasView.setEnterLabel(enterLabel)

        val cls = currentInputType and InputType.TYPE_MASK_CLASS
        if (cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE) {
            keyboardCanvasView.setLayer(KeyboardLayer.NUMBERS, animate = false)
        } else {
            keyboardCanvasView.setLayer(KeyboardLayer.ALPHA, animate = false)
        }

        if (emojiModeVisible) {
            setEmojiMode(false, animate = false)
        }

        applyThemeAndPrefs()
        refreshQuickEmojis()
        updateAutoCapitalization()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (!::keyboardCanvasView.isInitialized || emojiModeVisible) return
        if (keyboardCanvasView.getLayer() == KeyboardLayer.ALPHA &&
            keyboardCanvasView.getShiftState() != ShiftState.CAPS_LOCK
        ) {
            updateAutoCapitalization()
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (::keyboardPanel.isInitialized) {
            applyThemeAndPrefs()
        }
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (::keyboardPanel.isInitialized) {
            applyThemeAndPrefs()
        }
    }

    private fun applyThemeAndPrefs() {
        val isDark = when (prefs.themeMode) {
            PrefsManager.THEME_LIGHT -> false
            PrefsManager.THEME_DARK -> true
            else -> (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        }
        currentPalette = if (isDark) KeyboardPalette.Dark else KeyboardPalette.Light

        keyboardPanel.setBackgroundColor(currentPalette.background)
        emojiStripView.setPalette(currentPalette)
        keyboardCanvasView.setPalette(currentPalette)
        emojiPickerView.setPalette(currentPalette)
        bottomBarView.setPalette(currentPalette)
        keyOverlayView.setPalette(currentPalette)

        val kbHeightPx = dp(prefs.getKeyboardHeightDp())
        keyboardCanvasView.setKeyboardHeightPx(kbHeightPx)

        val stripHeightPx = if (prefs.showEmojiStrip && !emojiModeVisible) dp(46) else 0
        val stripLp = emojiStripView.layoutParams
        if (stripLp.height != stripHeightPx) {
            stripLp.height = stripHeightPx
            emojiStripView.layoutParams = stripLp
        }
        emojiStripView.visibility = if (prefs.showEmojiStrip && !emojiModeVisible) View.VISIBLE else View.GONE

        val emojiPanelHeightPx = kbHeightPx + if (prefs.showEmojiStrip) dp(46) else dp(32)
        val epLp = emojiPickerView.layoutParams
        if (epLp.height != emojiPanelHeightPx) {
            epLp.height = emojiPanelHeightPx
            emojiPickerView.layoutParams = epLp
        }
    }

    private fun refreshQuickEmojis() {
        emojiStripView.setEmojis(EmojiRepository.getRecents(this))
    }

    private fun commitEmoji(emoji: String) {
        feedback.performKeyTap(rootView)
        currentInputConnection?.commitText(emoji, 1)
        val updated = EmojiRepository.pushRecent(this, emoji)
        emojiStripView.setEmojis(updated)
    }

    private fun handleKeyAction(action: KeyAction, resolvedText: String?) {
        val ic = currentInputConnection ?: return

        when (action) {
            is KeyAction.Text -> {
                val text = resolvedText ?: action.value
                ic.commitText(text, 1)
                lastSpaceTapTime = 0L

                if (keyboardCanvasView.getLayer() == KeyboardLayer.ALPHA &&
                    keyboardCanvasView.getShiftState() == ShiftState.SINGLE
                ) {
                    keyboardCanvasView.setShiftState(ShiftState.OFF)
                }
            }

            is KeyAction.Space -> {
                val now = System.currentTimeMillis()
                if (prefs.doubleSpacePeriodEnabled &&
                    allowAutoCaps() &&
                    now - lastSpaceTapTime < 420L
                ) {
                    val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
                    if (before.length == 2 && before[1] == ' ' && before[0].isLetterOrDigit()) {
                        ic.deleteSurroundingText(1, 0)
                        ic.commitText(". ", 1)
                        lastSpaceTapTime = 0L
                        if (prefs.autoCapsEnabled) {
                            keyboardCanvasView.setShiftState(ShiftState.SINGLE)
                        }
                        return
                    }
                }
                ic.commitText(" ", 1)
                lastSpaceTapTime = now
            }

            is KeyAction.Backspace -> {
                lastSpaceTapTime = 0L
                handleBackspace()
            }

            is KeyAction.Shift -> {
                val now = System.currentTimeMillis()
                val current = keyboardCanvasView.getShiftState()
                val next = when {
                    current == ShiftState.CAPS_LOCK -> ShiftState.OFF
                    current == ShiftState.SINGLE && now - lastShiftTapTime < 340L -> ShiftState.CAPS_LOCK
                    current == ShiftState.SINGLE -> ShiftState.OFF
                    else -> ShiftState.SINGLE
                }
                lastShiftTapTime = now
                keyboardCanvasView.setShiftState(next)
            }

            is KeyAction.Enter -> {
                lastSpaceTapTime = 0L
                val handled = if (currentImeAction != EditorInfo.IME_ACTION_NONE &&
                    currentImeAction != EditorInfo.IME_ACTION_UNSPECIFIED
                ) {
                    ic.performEditorAction(currentImeAction)
                } else {
                    false
                }
                if (!handled) {
                    ic.commitText("\n", 1)
                }
            }

            is KeyAction.SwitchToNumbers -> keyboardCanvasView.setLayer(KeyboardLayer.NUMBERS, animate = true)
            is KeyAction.SwitchToSymbols -> keyboardCanvasView.setLayer(KeyboardLayer.SYMBOLS, animate = true)
            is KeyAction.SwitchToAlpha -> {
                keyboardCanvasView.setLayer(KeyboardLayer.ALPHA, animate = true)
                updateAutoCapitalization()
            }
            is KeyAction.ToggleEmoji -> setEmojiMode(true, animate = true)
        }
    }

    /**
     * Grapheme-cluster-aware backspace so emojis, skin tones, flags, and ZWJ sequences
     * are cleanly removed in a single tap without leaving broken replacement glyphs.
     */
    private fun handleBackspace() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            return
        }
        val before = ic.getTextBeforeCursor(32, 0)?.toString()
        if (before.isNullOrEmpty()) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            return
        }
        val iterator = BreakIterator.getCharacterInstance()
        iterator.setText(before)
        val end = iterator.last()
        val prev = iterator.previous()
        val count = if (prev != BreakIterator.DONE && end > prev) end - prev else 1
        ic.deleteSurroundingText(count, 0)
    }

    private fun setEmojiMode(show: Boolean, animate: Boolean = true) {
        if (emojiModeVisible == show) return
        emojiModeVisible = show
        keyOverlayView.clearAll()

        if (show) {
            emojiPickerView.reloadCategories(keepSelection = false)
            emojiStripView.visibility = View.GONE
            if (animate) {
                emojiPickerView.visibility = View.VISIBLE
                emojiPickerView.alpha = 0f
                emojiPickerView.translationY = dp(18).toFloat()
                emojiPickerView.animate().cancel()
                keyboardCanvasView.animate().cancel()
                emojiPickerView.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(170L)
                    .setInterpolator(iosEase)
                    .withLayer()
                    .start()

                keyboardCanvasView.animate()
                    .alpha(0f)
                    .setDuration(110L)
                    .withEndAction {
                        if (emojiModeVisible) keyboardCanvasView.visibility = View.GONE
                    }
                    .start()
            } else {
                keyboardCanvasView.visibility = View.GONE
                emojiPickerView.visibility = View.VISIBLE
                emojiPickerView.alpha = 1f
                emojiPickerView.translationY = 0f
            }
        } else {
            emojiStripView.visibility = if (prefs.showEmojiStrip) View.VISIBLE else View.GONE
            val stripLp = emojiStripView.layoutParams
            stripLp.height = if (prefs.showEmojiStrip) dp(46) else 0
            emojiStripView.layoutParams = stripLp

            if (animate) {
                keyboardCanvasView.visibility = View.VISIBLE
                keyboardCanvasView.alpha = 0f
                keyboardCanvasView.translationY = dp(14).toFloat()
                emojiPickerView.animate().cancel()
                keyboardCanvasView.animate().cancel()
                keyboardCanvasView.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(165L)
                    .setInterpolator(iosEase)
                    .withLayer()
                    .start()

                emojiPickerView.animate()
                    .alpha(0f)
                    .translationY(dp(12).toFloat())
                    .setDuration(115L)
                    .withEndAction {
                        if (!emojiModeVisible) emojiPickerView.visibility = View.GONE
                    }
                    .start()
            } else {
                emojiPickerView.visibility = View.GONE
                keyboardCanvasView.visibility = View.VISIBLE
                keyboardCanvasView.alpha = 1f
                keyboardCanvasView.translationY = 0f
            }
        }
    }

    private fun allowAutoCaps(): Boolean {
        val cls = currentInputType and InputType.TYPE_MASK_CLASS
        if (cls != InputType.TYPE_CLASS_TEXT) return false
        val variation = currentInputType and InputType.TYPE_MASK_VARIATION
        return variation != InputType.TYPE_TEXT_VARIATION_PASSWORD &&
            variation != InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD &&
            variation != InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD &&
            variation != InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS &&
            variation != InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS &&
            variation != InputType.TYPE_TEXT_VARIATION_URI
    }

    private fun updateAutoCapitalization() {
        if (!prefs.autoCapsEnabled || !allowAutoCaps()) {
            if (keyboardCanvasView.getShiftState() == ShiftState.SINGLE) {
                keyboardCanvasView.setShiftState(ShiftState.OFF)
            }
            return
        }
        val before = currentInputConnection?.getTextBeforeCursor(4, 0)?.toString().orEmpty()
        val shouldCap = before.isEmpty() ||
            before.endsWith("\n") ||
            Regex("[.!?]\\s+$").containsMatchIn(before)

        if (keyboardCanvasView.getShiftState() != ShiftState.CAPS_LOCK) {
            keyboardCanvasView.setShiftState(if (shouldCap) ShiftState.SINGLE else ShiftState.OFF)
        }
    }

    private fun launchVoiceTyping() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        if (imm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            for (info in imm.enabledInputMethodList) {
                val count = info.subtypeCount
                for (i in 0 until count) {
                    val subtype = info.getSubtypeAt(i)
                    if (subtype.mode.equals("voice", ignoreCase = true)) {
                        switchInputMethod(info.id, subtype)
                        return
                    }
                }
            }
        }
        Toast.makeText(this, R.string.voice_unavailable, Toast.LENGTH_SHORT).show()
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

    override fun onDestroy() {
        prefs.prefs.unregisterOnSharedPreferenceChangeListener(this)
        super.onDestroy()
    }
}
