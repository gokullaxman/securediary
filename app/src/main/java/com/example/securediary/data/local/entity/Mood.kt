package com.example.securediary.data.local.entity

enum class Mood(
    val emoji: String,
    val displayName: String,
    val colorHex: Long
) {
    HAPPY("😊", "Happy", 0xFFFFD54F),
    SAD("😢", "Sad", 0xFF64B5F6),
    NEUTRAL("😐", "Neutral", 0xFFB0BEC5),
    ANXIOUS("😰", "Anxious", 0xFFBA68C8),
    EXCITED("🤩", "Excited", 0xFFFF8A65),
    ANGRY("😠", "Angry", 0xFFE57373),
    GRATEFUL("🙏", "Grateful", 0xFF81C784),
    TIRED("🥱", "Tired", 0xFFA1887F);

    companion object {
        fun fromString(value: String?): Mood? {
            if (value.isNullOrBlank()) return null
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
        }
    }
}
