package com.mithuseekho.domain.model

/**
 * A single word/concept within a lesson.
 *
 * @param id Unique identifier for this word (e.g., "color_red")
 * @param hindiWord The Hindi word in Devanagari script (e.g., "लाल")
 * @param hindiTransliteration Romanized Hindi (e.g., "laal") for TTS fallback
 * @param englishWord English translation (e.g., "Red") for bilingual mode
 * @param audioResName Resource name for the pronunciation audio (maps to R.raw)
 * @param imageResName Resource name for the visual representation (maps to R.drawable)
 * @param colorHex Optional hex color for color-type lessons (e.g., "#FF0000")
 */
data class LessonWord(
    val id: String,
    val hindiWord: String,
    val hindiTransliteration: String,
    val englishWord: String,
    val audioResName: String,
    val imageResName: String,
    val colorHex: String? = null
)
