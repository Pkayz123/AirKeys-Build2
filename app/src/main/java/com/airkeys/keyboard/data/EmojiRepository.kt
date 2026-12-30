package com.airkeys.keyboard.data

import android.content.Context
import android.graphics.Typeface

data class EmojiCategory(
    val id: String,
    val icon: String,
    val label: String,
    val emojis: List<String>
)

object EmojiRepository {

    private const val PREFS_NAME = "airkeys_emoji_recents"
    private const val KEY_RECENTS = "recent_list"
    private const val MAX_RECENTS = 27
    private const val SEPARATOR = "\u001F"

    // Default quick strip matching the exact inspired look on first launch
    val defaultQuickEmojis: List<String> = listOf(
        "😘", "😒", "😍", "🤣", "😊", "😁", "😉", "😎", "😢",
        "😂", "❤️", "🔥", "🙏", "👍", "😭", "🥰", "✨", "🎉"
    )

    private var cachedCustomTypeface: Typeface? = null
    private var triedLoadCustomTypeface: Boolean = false

    /**
     * Optional hook: if a user drops a legally licensed emoji font (e.g. Noto Color Emoji
     * or Twemoji) into app/src/main/assets/fonts/emoji.ttf, AirKeys uses it automatically.
     * Otherwise Android renders crisp system emojis natively with zero extra APK bloat.
     */
    fun getEmojiTypeface(context: Context): Typeface? {
        if (!triedLoadCustomTypeface) {
            triedLoadCustomTypeface = true
            cachedCustomTypeface = try {
                Typeface.createFromAsset(context.assets, "fonts/emoji.ttf")
            } catch (_: Exception) {
                null
            }
        }
        return cachedCustomTypeface
    }

    fun getRecents(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_RECENTS, null) ?: return defaultQuickEmojis
        val list = raw.split(SEPARATOR).filter { it.isNotBlank() }
        return if (list.isEmpty()) defaultQuickEmojis else list
    }

    fun pushRecent(context: Context, emoji: String): List<String> {
        val current = getRecents(context).toMutableList()
        current.remove(emoji)
        current.add(0, emoji)
        val trimmed = current.take(MAX_RECENTS)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECENTS, trimmed.joinToString(SEPARATOR))
            .apply()
        return trimmed
    }

    fun resetRecents(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_RECENTS)
            .apply()
    }

    val staticCategories: List<EmojiCategory> = listOf(
        EmojiCategory(
            id = "smileys",
            icon = "😀",
            label = "Smileys",
            emojis = listOf(
                "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂",
                "🙂", "🙃", "🫠", "😉", "😊", "😇", "🥰", "😍",
                "🤩", "😘", "😗", "☺️", "😚", "😙", "🥲", "😋",
                "😛", "😜", "🤪", "😝", "🤑", "🤗", "🤭", "🫢",
                "🫣", "🤫", "🤔", "🫡", "🤐", "🤨", "😐", "😑",
                "😶", "🫥", "😏", "😒", "🙄", "😬", "😮‍💨", "🤥",
                "😌", "😔", "😪", "🤤", "😴", "😷", "🤒", "🤕",
                "🤢", "🤮", "🤧", "🥵", "🥶", "🥴", "😵", "😵‍💫",
                "🤯", "🤠", "🥳", "🥸", "😎", "🤓", "🧐", "😕",
                "🫤", "😟", "🙁", "☹️", "😮", "😯", "😲", "😳",
                "🥺", "🥹", "😦", "😧", "😨", "😰", "😥", "😢",
                "😭", "😱", "😖", "😣", "😞", "😓", "😩", "😫",
                "🥱", "😤", "😡", "😠", "🤬", "😈", "👿", "💀",
                "☠️", "💩", "🤡", "👹", "👺", "👻", "👽", "👾",
                "🤖", "😺", "😸", "😹", "😻", "😼", "😽", "🙀"
            )
        ),
        EmojiCategory(
            id = "gestures",
            icon = "👋",
            label = "People & Hands",
            emojis = listOf(
                "👋", "🤚", "🖐️", "✋", "🖖", "🫱", "🫲", "👌",
                "🤌", "🤏", "✌️", "🤞", "🫰", "🤟", "🤘", "🤙",
                "👈", "👉", "👆", "🖕", "👇", "☝️", "🫵", "👍",
                "👎", "✊", "👊", "🤛", "🤜", "👏", "🙌", "🫶",
                "👐", "🤲", "🤝", "🙏", "✍️", "💅", "🤳", "💪",
                "🦾", "🦵", "🦶", "👂", "🦻", "👃", "🧠", "🫀",
                "🦷", "🦴", "👀", "👁️", "👅", "👄", "🫦", "💋",
                "👶", "🧒", "👦", "👧", "🧑", "👱", "👨", "👩",
                "🧔", "🧓", "👴", "👵", "🙋", "🤷", "🤦", "💃",
                "🕺", "🏃", "🚶", "🧘", "👑", "🎓", "🧢", "🕶️"
            )
        ),
        EmojiCategory(
            id = "hearts",
            icon = "❤️",
            label = "Hearts & Vibes",
            emojis = listOf(
                "❤️", "🩷", "🧡", "💛", "💚", "💙", "🩵", "💜",
                "🤎", "🖤", "🩶", "🤍", "💔", "❤️‍🔥", "❤️‍🩹", "❣️",
                "💕", "💞", "💓", "💗", "💖", "💘", "💝", "💟",
                "💌", "💢", "💥", "💫", "💦", "💨", "🕳️", "💬",
                "🗨️", "🗯️", "💭", "💤", "🔥", "✨", "🌟", "⭐",
                "🌈", "☀️", "🌙", "⚡", "❄️", "💧", "🌊", "💯",
                "💢", "🎯", "🏆", "🥇", "🎉", "🎊", "🎁", "🎈"
            )
        ),
        EmojiCategory(
            id = "animals",
            icon = "🐶",
            label = "Animals & Nature",
            emojis = listOf(
                "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼",
                "🐻‍❄️", "🐨", "🐯", "🦁", "🐮", "🐷", "🐸", "🐵",
                "🙈", "🙉", "🙊", "🐔", "🐧", "🐦", "🐤", "🦆",
                "🦅", "🦉", "🦇", "🐺", "🐗", "🐴", "🦄", "🐝",
                "🐛", "🦋", "🐌", "🐞", "🐜", "🐢", "🐍", "🦎",
                "🐙", "🦑", "🐬", "🐳", "🦈", "🐊", "🐘", "🦒",
                "🌸", "🌺", "🌻", "🌹", "🌷", "🌼", "🍀", "🌿",
                "🌴", "🌵", "🍁", "🍂", "🍄", "🌾", "🌍", "🪐"
            )
        ),
        EmojiCategory(
            id = "food",
            icon = "🍔",
            label = "Food & Drink",
            emojis = listOf(
                "🍏", "🍎", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇",
                "🍓", "🫐", "🍈", "🍒", "🍑", "🥭", "🍍", "🥥",
                "🥝", "🍅", "🥑", "🥦", "🌶️", "🌽", "🥕", "🥔",
                "🍞", "🥐", "🥖", "🧀", "🥚", "🍳", "🥞", "🧇",
                "🥓", "🥩", "🍗", "🍖", "🌭", "🍔", "🍟", "🍕",
                "🥪", "🌮", "🌯", "🥗", "🍝", "🍜", "🍲",
                "🍛", "🍣", "🍱", "🍚", "🍦", "🍨", "🍩", "🍪",
                "🎂", "🍰", "🧁", "🍫", "🍬", "☕", "🍵", "🥤",
                "🧋", "🧃", "🍺", "🍷", "🥂", "🍹", "🍾", "🧊"
            )
        ),
        EmojiCategory(
            id = "travel",
            icon = "✈️",
            label = "Travel & Places",
            emojis = listOf(
                "🚗", "🚕", "🚙", "🚌", "🚎", "🏎️", "🚓", "🚑",
                "🚒", "🚐", "🛻", "🚚", "🏍️", "🛵", "🚲", "🛴",
                "🚨", "🚦", "⚓", "⛵", "🚤", "🛳️", "✈️", "🛫",
                "🛬", "🚁", "🚀", "🛸", "🏠", "🏡", "🏢", "🏥",
                "🏦", "🏨", "🏫", "🏛️", "⛪", "🕌", "🗽", "🗼",
                "🗺️", "🧭", "🏔️", "🌋", "🏕️", "🏖️", "🏜️", "🏝️",
                "🏟️", "🎡", "🎢", "🌉", "🌃", "🌆", "🌅", "🌄"
            )
        ),
        EmojiCategory(
            id = "activities",
            icon = "⚽",
            label = "Activities",
            emojis = listOf(
                "⚽", "🏀", "🏈", "⚾", "🥎", "🎾", "🏐", "🏉",
                "🎱", "🏓", "🏸", "🏒", "🥊", "🥋", "⛳", "🎣",
                "🎿", "🏂", "🏊", "🚴", "🏋️", "🤸", "🏆", "🥇",
                "🥈", "🥉", "🏅", "🎖️", "🎫", "🎭", "🎨", "🎬",
                "🎤", "🎧", "🎼", "🎹", "🥁", "🎷", "🎺", "🎸",
                "🎻", "🎲", "♟️", "🎯", "🎳", "🎮", "🕹️", "🧩"
            )
        ),
        EmojiCategory(
            id = "objects",
            icon = "💡",
            label = "Objects & Symbols",
            emojis = listOf(
                "⌚", "📱", "📲", "💻", "⌨️", "🖥️", "🖨️", "🖱️",
                "📷", "📸", "📹", "🎥", "📞", "☎️", "📺", "📻",
                "🔋", "🔌", "💡", "🔦", "🕯️", "💵", "💰", "💳",
                "💎", "⚖️", "🔧", "🔨", "⚙️", "🔒", "🔓", "🔑",
                "📦", "✉️", "📝", "📚", "📖", "📎", "✂️", "📌",
                "✅", "☑️", "❌", "⚠️", "🚫", "❓", "❗", "‼️",
                "➡️", "⬅️", "⬆️", "⬇️", "🔄", "➕", "➖", "♻️"
            )
        ),
        EmojiCategory(
            id = "flags",
            icon = "🇬🇭",
            label = "Flags",
            emojis = listOf(
                "🇬🇭", "🇳🇬", "🇿🇦", "🇰🇪", "🇪🇬", "🇪🇹", "🇸🇳", "🇨🇮",
                "🇺🇸", "🇬🇧", "🇨🇦", "🇦🇺", "🇳🇿", "🇮🇪", "🇫🇷", "🇩🇪",
                "🇪🇸", "🇮🇹", "🇵🇹", "🇳🇱", "🇧🇪", "🇨🇭", "🇸🇪", "🇳🇴",
                "🇩🇰", "🇫🇮", "🇵🇱", "🇬🇷", "🇹🇷", "🇦🇪", "🇸🇦", "🇶🇦",
                "🇮🇳", "🇵🇰", "🇨🇳", "🇯🇵", "🇰🇷", "🇸🇬", "🇵🇭", "🇮🇩",
                "🇧🇷", "🇦🇷", "🇲🇽", "🇨🇴", "🇯🇲", "🇹🇹", "🇺🇦", "🏁"
            )
        )
    )

    fun buildCategories(context: Context): List<EmojiCategory> {
        val recent = EmojiCategory(
            id = "recents",
            icon = "🕘",
            label = "Recent",
            emojis = getRecents(context)
        )
        return listOf(recent) + staticCategories
    }
}
