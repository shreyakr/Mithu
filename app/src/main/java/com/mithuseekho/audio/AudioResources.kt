package com.mithuseekho.audio

import com.mithuseekho.R

/**
 * Maps word IDs and common phrases to R.raw audio resource IDs.
 *
 * This is the single source of truth for audio resource lookups. All audio playback
 * in the app should go through this object rather than referencing R.raw directly,
 * so that we can:
 * 1. Swap placeholder files for real recordings without changing calling code
 * 2. Add fallback logic (unknown words fall back to [R.raw.audio_placeholder])
 * 3. Keep audio resource references centralized for easy auditing
 *
 * In the MVP, all resources point to placeholder silent audio files.
 * These will be replaced with real Hindi voice recordings as they become available.
 */
object AudioResources {

    // ── Common phrases ──────────────────────────────────────────────────

    /** "Bolo..." (Say it) — prompt for the child to repeat the word */
    fun getBoloAudio(): Int = R.raw.audio_bolo

    /** "Shabash!" (Well done!) — positive reinforcement after the child responds */
    fun getEncouragementAudio(): Int = R.raw.audio_shabash

    /** "Yeh hai..." (This is...) — intro phrase before presenting a new word */
    fun getIntroAudio(): Int = R.raw.audio_yeh_hai

    /** "Namaste dost!" (Hello friend!) — greeting at session start */
    fun getNamasteAudio(): Int = R.raw.audio_namaste

    /** "Bye bye!" — farewell at session end */
    fun getByeByeAudio(): Int = R.raw.audio_bye_bye

    // ── Word-specific audio ─────────────────────────────────────────────

    /**
     * Returns the audio resource for a Hindi word given its stable word ID.
     *
     * @param wordId Stable identifier matching the word in the content database,
     *               e.g. "color_red", "color_blue"
     * @return R.raw resource ID, or [R.raw.audio_placeholder] if the word has no mapping
     */
    fun getWordAudio(wordId: String): Int =
        wordAudioMap[wordId] ?: R.raw.audio_placeholder

    private val wordAudioMap = mapOf(
        "color_red" to R.raw.audio_laal,
        "color_blue" to R.raw.audio_neela,
        "color_yellow" to R.raw.audio_peela,
        "color_green" to R.raw.audio_hara,
        "color_orange" to R.raw.audio_narangi,
        "color_purple" to R.raw.audio_baingani,
        "color_pink" to R.raw.audio_gulabi,
        "color_white" to R.raw.audio_safed
    )

    // ── Question audio ──────────────────────────────────────────────────

    /**
     * Returns the audio resource for a question about a word.
     * E.g. "Laal kahan hai?" (Where is red?)
     *
     * @param wordId Stable identifier matching the word in the content database
     * @return R.raw resource ID, or [R.raw.audio_placeholder] if the word has no mapping
     */
    fun getQuestionAudio(wordId: String): Int =
        questionAudioMap[wordId] ?: R.raw.audio_placeholder

    private val questionAudioMap = mapOf(
        "color_red" to R.raw.audio_laal_kahan_hai,
        "color_blue" to R.raw.audio_neela_kahan_hai,
        "color_yellow" to R.raw.audio_peela_kahan_hai,
        "color_green" to R.raw.audio_hara_kahan_hai,
        "color_orange" to R.raw.audio_narangi_kahan_hai,
        "color_purple" to R.raw.audio_baingani_kahan_hai,
        "color_pink" to R.raw.audio_gulabi_kahan_hai,
        "color_white" to R.raw.audio_safed_kahan_hai
    )
}
