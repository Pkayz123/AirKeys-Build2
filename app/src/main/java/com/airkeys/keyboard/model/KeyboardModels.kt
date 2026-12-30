package com.airkeys.keyboard.model

import android.graphics.Color
import android.graphics.RectF

enum class KeyboardLayer {
    ALPHA,
    NUMBERS,
    SYMBOLS
}

enum class ShiftState {
    OFF,
    SINGLE,
    CAPS_LOCK
}

enum class KeyStyle {
    PRIMARY,    // White key (letters, smiley, space)
    SPECIAL,    // Cool gray key (123, backspace, inactive shift)
    ACCENT      // iOS vibrant blue key (return/send/search/go/done)
}

sealed class KeyAction {
    data class Text(val value: String) : KeyAction()
    object Shift : KeyAction()
    object Backspace : KeyAction()
    object Space : KeyAction()
    object Enter : KeyAction()
    object SwitchToNumbers : KeyAction()
    object SwitchToSymbols : KeyAction()
    object SwitchToAlpha : KeyAction()
    object ToggleEmoji : KeyAction()
}

data class KeySpec(
    val label: String,
    val action: KeyAction,
    val weight: Float = 1f,
    val style: KeyStyle = KeyStyle.PRIMARY,
    val alternates: List<String> = emptyList(),
    val showPopup: Boolean = true
)

class KeySlot(
    val spec: KeySpec,
    val visualRect: RectF = RectF(),
    val hitRect: RectF = RectF(),
    var pressProgress: Float = 0f // 0f idle -> 1f pressed
)

data class KeyboardPalette(
    val isDark: Boolean,
    val background: Int,
    val keyPrimary: Int,
    val keyPrimaryPressed: Int,
    val keySpecial: Int,
    val keySpecialPressed: Int,
    val keyAccent: Int,
    val keyAccentPressed: Int,
    val keyShadow: Int,
    val textPrimary: Int,
    val textSpecial: Int,
    val textAccent: Int,
    val iconMuted: Int,
    val popupBackground: Int,
    val popupStroke: Int,
    val popupHighlight: Int,
    val trackpadDimText: Int,
    val emojiTabSelectedBg: Int,
    val divider: Int
) {
    companion object {
        val Light = KeyboardPalette(
            isDark = false,
            background = Color.parseColor("#D1D3D9"),
            keyPrimary = Color.parseColor("#FFFFFF"),
            keyPrimaryPressed = Color.parseColor("#E5E7EC"),
            keySpecial = Color.parseColor("#ADB3BC"),
            keySpecialPressed = Color.parseColor("#9299A5"),
            keyAccent = Color.parseColor("#007AFF"),
            keyAccentPressed = Color.parseColor("#0062CC"),
            keyShadow = Color.parseColor("#888A8F"),
            textPrimary = Color.parseColor("#000000"),
            textSpecial = Color.parseColor("#000000"),
            textAccent = Color.parseColor("#FFFFFF"),
            iconMuted = Color.parseColor("#54575C"),
            popupBackground = Color.parseColor("#FFFFFF"),
            popupStroke = Color.parseColor("#B9BBC0"),
            popupHighlight = Color.parseColor("#007AFF"),
            trackpadDimText = Color.parseColor("#44000000"),
            emojiTabSelectedBg = Color.parseColor("#B8BCC6"),
            divider = Color.parseColor("#BCBEC4")
        )

        val Dark = KeyboardPalette(
            isDark = true,
            background = Color.parseColor("#1C1C1E"),
            keyPrimary = Color.parseColor("#636366"),
            keyPrimaryPressed = Color.parseColor("#7D7D82"),
            keySpecial = Color.parseColor("#424245"),
            keySpecialPressed = Color.parseColor("#5B5B60"),
            keyAccent = Color.parseColor("#0A84FF"),
            keyAccentPressed = Color.parseColor("#0066CC"),
            keyShadow = Color.parseColor("#0D0D0F"),
            textPrimary = Color.parseColor("#FFFFFF"),
            textSpecial = Color.parseColor("#FFFFFF"),
            textAccent = Color.parseColor("#FFFFFF"),
            iconMuted = Color.parseColor("#C7C7CC"),
            popupBackground = Color.parseColor("#48484A"),
            popupStroke = Color.parseColor("#2C2C2E"),
            popupHighlight = Color.parseColor("#0A84FF"),
            trackpadDimText = Color.parseColor("#44FFFFFF"),
            emojiTabSelectedBg = Color.parseColor("#3A3A3C"),
            divider = Color.parseColor("#38383A")
        )
    }
}
