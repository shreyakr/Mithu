package com.mithuseekho.data.bundled

import android.content.Context
import com.google.gson.Gson
import com.mithuseekho.domain.model.GameType
import com.mithuseekho.domain.model.Lesson
import com.mithuseekho.domain.model.LessonBatch
import com.mithuseekho.domain.model.LessonWord

/**
 * Loads lesson data from bundled JSON assets.
 *
 * Lessons are parsed once and cached in memory for the lifetime of this instance.
 * This is the source of truth for lesson content (words, batches, game configs).
 *
 * Purpose: Provide offline-first lesson content without network dependency.
 * Input: JSON files in the `assets/bundled/` directory.
 * Output: Domain [Lesson] objects ready for use by the repository layer.
 * Assumptions: JSON files are well-formed and match the expected schema.
 */
class BundledLessonDataSource(private val context: Context) {

    private var cachedLessons: List<Lesson>? = null

    /**
     * Loads all lessons from the bundled JSON.
     * Results are cached after first load to avoid repeated file I/O and parsing.
     *
     * @return All lessons from the bundled content
     */
    fun loadAllLessons(): List<Lesson> {
        cachedLessons?.let { return it }

        val json = readJsonFromAssets("bundled/level1_lessons.json")
        val lessons = parseLessonsFromJson(json)
        cachedLessons = lessons
        return lessons
    }

    /**
     * Returns lessons belonging to a specific level, sorted by their order within that level.
     *
     * @param levelNumber The level to filter by (1-based)
     * @return Lessons for the given level, sorted by [Lesson.orderInLevel]
     */
    fun getLessonsForLevel(levelNumber: Int): List<Lesson> {
        return loadAllLessons()
            .filter { it.levelNumber == levelNumber }
            .sortedBy { it.orderInLevel }
    }

    /**
     * Finds a specific lesson by its unique ID.
     *
     * @param lessonId The lesson identifier (e.g., "colors")
     * @return The matching lesson, or null if not found
     */
    fun getLesson(lessonId: String): Lesson? {
        return loadAllLessons().find { it.id == lessonId }
    }

    private fun readJsonFromAssets(fileName: String): String {
        return context.assets.open(fileName)
            .bufferedReader()
            .use { it.readText() }
    }

    companion object {
        /**
         * Parses a JSON string into a list of domain [Lesson] objects.
         *
         * Exposed as a companion function so that unit tests can verify parsing
         * logic without needing a real Android Context.
         *
         * @param json Raw JSON string matching the bundled lessons schema
         * @return Parsed list of domain lessons
         */
        fun parseLessonsFromJson(json: String): List<Lesson> {
            val lessonsData = Gson().fromJson(json, BundledLessonsJson::class.java)
            return lessonsData.lessons.map { it.toDomain() }
        }
    }
}

// --- Internal JSON DTO classes for Gson deserialization ---
// These mirror the JSON structure and are mapped to domain models via toDomain().

internal data class BundledLessonsJson(
    val lessons: List<LessonJson>
)

internal data class LessonJson(
    val id: String,
    val titleHindi: String,
    val titleEnglish: String,
    val levelNumber: Int,
    val orderInLevel: Int,
    val stickerRewardId: String,
    val iconResName: String,
    val gameTypes: List<String>,
    val batches: List<BatchJson>
) {
    fun toDomain(): Lesson = Lesson(
        id = id,
        titleHindi = titleHindi,
        titleEnglish = titleEnglish,
        levelNumber = levelNumber,
        orderInLevel = orderInLevel,
        batches = batches.map { it.toDomain() },
        gameTypes = gameTypes.map { GameType.valueOf(it) },
        stickerRewardId = stickerRewardId,
        iconResName = iconResName
    )
}

internal data class BatchJson(
    val batchIndex: Int,
    val words: List<WordJson>
) {
    fun toDomain(): LessonBatch = LessonBatch(
        batchIndex = batchIndex,
        words = words.map { it.toDomain() }
    )
}

internal data class WordJson(
    val id: String,
    val hindiWord: String,
    val hindiTransliteration: String,
    val englishWord: String,
    val audioResName: String,
    val imageResName: String,
    val colorHex: String? = null
) {
    fun toDomain(): LessonWord = LessonWord(
        id = id,
        hindiWord = hindiWord,
        hindiTransliteration = hindiTransliteration,
        englishWord = englishWord,
        audioResName = audioResName,
        imageResName = imageResName,
        colorHex = colorHex
    )
}
