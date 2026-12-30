package com.airkeys.keyboard.data

import com.airkeys.keyboard.model.KeyAction
import com.airkeys.keyboard.model.KeySpec
import com.airkeys.keyboard.model.KeyStyle
import com.airkeys.keyboard.model.KeyboardLayer

object KeyboardLayouts {

    private val letterAlternates: Map<String, List<String>> = mapOf(
        "a" to listOf("à", "á", "â", "ä", "æ", "ã", "å", "ā"),
        "c" to listOf("ç", "ć", "č"),
        "e" to listOf("è", "é", "ê", "ë", "ē", "ė", "ę"),
        "i" to listOf("î", "ï", "í", "ī", "į", "ì"),
        "l" to listOf("ł"),
        "n" to listOf("ñ", "ń"),
        "o" to listOf("ô", "ö", "ò", "ó", "œ", "ø", "ō", "õ"),
        "s" to listOf("ß", "ś", "š"),
        "u" to listOf("û", "ü", "ù", "ú", "ū"),
        "y" to listOf("ÿ"),
        "z" to listOf("ž", "ź", "ż")
    )

    private val symbolAlternates: Map<String, List<String>> = mapOf(
        "-" to listOf("–", "—", "•"),
        "/" to listOf("\\"),
        "$" to listOf("€", "£", "¥", "¢", "₵", "₦"),
        "&" to listOf("§"),
        "\"" to listOf("“", "”", "„", "«", "»"),
        "." to listOf("…"),
        "?" to listOf("¿"),
        "!" to listOf("¡"),
        "'" to listOf("‘", "’", "`"),
        "%" to listOf("‰"),
        "=" to listOf("≈", "≠", "≤", "≥"),
        "0" to listOf("°")
    )

    private fun letter(ch: String): KeySpec = KeySpec(
        label = ch,
        action = KeyAction.Text(ch),
        weight = 1f,
        style = KeyStyle.PRIMARY,
        alternates = letterAlternates[ch] ?: emptyList(),
        showPopup = true
    )

    private fun sym(ch: String, weight: Float = 1f): KeySpec = KeySpec(
        label = ch,
        action = KeyAction.Text(ch),
        weight = weight,
        style = KeyStyle.PRIMARY,
        alternates = symbolAlternates[ch] ?: emptyList(),
        showPopup = true
    )

    fun buildRows(layer: KeyboardLayer, enterLabel: String): List<List<KeySpec>> {
        return when (layer) {
            KeyboardLayer.ALPHA -> listOf(
                listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").map(::letter),
                listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").map(::letter),
                listOf(
                    KeySpec("", KeyAction.Shift, weight = 1.32f, style = KeyStyle.PRIMARY, showPopup = false),
                    letter("z"), letter("x"), letter("c"), letter("v"),
                    letter("b"), letter("n"), letter("m"),
                    KeySpec("", KeyAction.Backspace, weight = 1.32f, style = KeyStyle.SPECIAL, showPopup = false)
                ),
                listOf(
                    KeySpec("123", KeyAction.SwitchToNumbers, weight = 1.55f, style = KeyStyle.SPECIAL, showPopup = false),
                    KeySpec("", KeyAction.ToggleEmoji, weight = 1.05f, style = KeyStyle.PRIMARY, showPopup = false),
                    KeySpec("space", KeyAction.Space, weight = 4.9f, style = KeyStyle.PRIMARY, showPopup = false),
                    KeySpec(enterLabel, KeyAction.Enter, weight = 2.5f, style = KeyStyle.ACCENT, showPopup = false)
                )
            )

            KeyboardLayer.NUMBERS -> listOf(
                listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { sym(it) },
                listOf("-", "/", ":", ";", "(", ")", "$", "&", "@", "\"").map { sym(it) },
                listOf(
                    KeySpec("#+=", KeyAction.SwitchToSymbols, weight = 1.48f, style = KeyStyle.SPECIAL, showPopup = false),
                    sym(".", 1.35f), sym(",", 1.35f), sym("?", 1.35f), sym("!", 1.35f), sym("'", 1.35f),
                    KeySpec("", KeyAction.Backspace, weight = 1.48f, style = KeyStyle.SPECIAL, showPopup = false)
                ),
                listOf(
                    KeySpec("ABC", KeyAction.SwitchToAlpha, weight = 1.55f, style = KeyStyle.SPECIAL, showPopup = false),
                    KeySpec("", KeyAction.ToggleEmoji, weight = 1.05f, style = KeyStyle.PRIMARY, showPopup = false),
                    KeySpec("space", KeyAction.Space, weight = 4.9f, style = KeyStyle.PRIMARY, showPopup = false),
                    KeySpec(enterLabel, KeyAction.Enter, weight = 2.5f, style = KeyStyle.ACCENT, showPopup = false)
                )
            )

            KeyboardLayer.SYMBOLS -> listOf(
                listOf("[", "]", "{", "}", "#", "%", "^", "*", "+", "=").map { sym(it) },
                listOf("_", "\\", "|", "~", "<", ">", "€", "£", "¥", "•").map { sym(it) },
                listOf(
                    KeySpec("123", KeyAction.SwitchToNumbers, weight = 1.48f, style = KeyStyle.SPECIAL, showPopup = false),
                    sym(".", 1.35f), sym(",", 1.35f), sym("?", 1.35f), sym("!", 1.35f), sym("'", 1.35f),
                    KeySpec("", KeyAction.Backspace, weight = 1.48f, style = KeyStyle.SPECIAL, showPopup = false)
                ),
                listOf(
                    KeySpec("ABC", KeyAction.SwitchToAlpha, weight = 1.55f, style = KeyStyle.SPECIAL, showPopup = false),
                    KeySpec("", KeyAction.ToggleEmoji, weight = 1.05f, style = KeyStyle.PRIMARY, showPopup = false),
                    KeySpec("space", KeyAction.Space, weight = 4.9f, style = KeyStyle.PRIMARY, showPopup = false),
                    KeySpec(enterLabel, KeyAction.Enter, weight = 2.5f, style = KeyStyle.ACCENT, showPopup = false)
                )
            )
        }
    }
}
