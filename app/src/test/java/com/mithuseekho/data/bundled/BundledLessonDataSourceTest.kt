package com.mithuseekho.data.bundled

import com.mithuseekho.domain.model.GameType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Tests for [BundledLessonDataSource] JSON parsing and domain mapping.
 *
 * These tests exercise the static [BundledLessonDataSource.parseLessonsFromJson]
 * function directly, avoiding the need for an Android Context.
 */
class BundledLessonDataSourceTest {

    // The same JSON content that lives in assets/bundled/level1_lessons.json,
    // inlined here so tests run on pure JVM without Android resources.
    private val colorsLessonJson = """
    {
      "lessons": [
        {
          "id": "colors",
          "titleHindi": "रंग",
          "titleEnglish": "Colors",
          "levelNumber": 1,
          "orderInLevel": 0,
          "stickerRewardId": "sticker_colors",
          "iconResName": "ic_lesson_colors",
          "gameTypes": ["I_SPY", "COLOR_SORT"],
          "batches": [
            {
              "batchIndex": 0,
              "words": [
                {
                  "id": "color_red",
                  "hindiWord": "लाल",
                  "hindiTransliteration": "laal",
                  "englishWord": "Red",
                  "audioResName": "audio_laal",
                  "imageResName": "img_color_red",
                  "colorHex": "#FF0000"
                },
                {
                  "id": "color_blue",
                  "hindiWord": "नीला",
                  "hindiTransliteration": "neela",
                  "englishWord": "Blue",
                  "audioResName": "audio_neela",
                  "imageResName": "img_color_blue",
                  "colorHex": "#0000FF"
                },
                {
                  "id": "color_yellow",
                  "hindiWord": "पीला",
                  "hindiTransliteration": "peela",
                  "englishWord": "Yellow",
                  "audioResName": "audio_peela",
                  "imageResName": "img_color_yellow",
                  "colorHex": "#FFD700"
                },
                {
                  "id": "color_green",
                  "hindiWord": "हरा",
                  "hindiTransliteration": "hara",
                  "englishWord": "Green",
                  "audioResName": "audio_hara",
                  "imageResName": "img_color_green",
                  "colorHex": "#00AA00"
                }
              ]
            },
            {
              "batchIndex": 1,
              "words": [
                {
                  "id": "color_orange",
                  "hindiWord": "नारंगी",
                  "hindiTransliteration": "narangi",
                  "englishWord": "Orange",
                  "audioResName": "audio_narangi",
                  "imageResName": "img_color_orange",
                  "colorHex": "#FF8C00"
                },
                {
                  "id": "color_purple",
                  "hindiWord": "बैंगनी",
                  "hindiTransliteration": "baingani",
                  "englishWord": "Purple",
                  "audioResName": "audio_baingani",
                  "imageResName": "img_color_purple",
                  "colorHex": "#800080"
                },
                {
                  "id": "color_pink",
                  "hindiWord": "गुलाबी",
                  "hindiTransliteration": "gulabi",
                  "englishWord": "Pink",
                  "audioResName": "audio_gulabi",
                  "imageResName": "img_color_pink",
                  "colorHex": "#FF69B4"
                },
                {
                  "id": "color_white",
                  "hindiWord": "सफ़ेद",
                  "hindiTransliteration": "safed",
                  "englishWord": "White",
                  "audioResName": "audio_safed",
                  "imageResName": "img_color_white",
                  "colorHex": "#FFFFFF"
                }
              ]
            }
          ]
        }
      ]
    }
    """.trimIndent()

    @Test
    fun `parseLessonsFromJson returns one lesson for colors JSON`() {
        val lessons = BundledLessonDataSource.parseLessonsFromJson(colorsLessonJson)

        assertEquals(1, lessons.size)
    }

    @Test
    fun `colors lesson has correct metadata`() {
        val lesson = BundledLessonDataSource.parseLessonsFromJson(colorsLessonJson).first()

        assertEquals("colors", lesson.id)
        assertEquals("रंग", lesson.titleHindi)
        assertEquals("Colors", lesson.titleEnglish)
        assertEquals(1, lesson.levelNumber)
        assertEquals(0, lesson.orderInLevel)
        assertEquals("sticker_colors", lesson.stickerRewardId)
        assertEquals("ic_lesson_colors", lesson.iconResName)
    }

    @Test
    fun `colors lesson has two batches`() {
        val lesson = BundledLessonDataSource.parseLessonsFromJson(colorsLessonJson).first()

        assertEquals(2, lesson.batches.size)
        assertEquals(0, lesson.batches[0].batchIndex)
        assertEquals(1, lesson.batches[1].batchIndex)
    }

    @Test
    fun `each batch has exactly four words`() {
        val lesson = BundledLessonDataSource.parseLessonsFromJson(colorsLessonJson).first()

        assertEquals(4, lesson.batches[0].words.size)
        assertEquals(4, lesson.batches[1].words.size)
    }

    @Test
    fun `total word count across batches is eight`() {
        val lesson = BundledLessonDataSource.parseLessonsFromJson(colorsLessonJson).first()

        assertEquals(8, lesson.wordCount)
        assertEquals(8, lesson.allWords.size)
    }

    @Test
    fun `game types are parsed correctly as I_SPY and COLOR_SORT`() {
        val lesson = BundledLessonDataSource.parseLessonsFromJson(colorsLessonJson).first()

        assertEquals(2, lesson.gameTypes.size)
        assertEquals(GameType.I_SPY, lesson.gameTypes[0])
        assertEquals(GameType.COLOR_SORT, lesson.gameTypes[1])
    }

    @Test
    fun `colorHex values are preserved for all words`() {
        val lesson = BundledLessonDataSource.parseLessonsFromJson(colorsLessonJson).first()
        val allWords = lesson.allWords

        // Every word in the colors lesson should have a non-null colorHex
        allWords.forEach { word ->
            assertNotNull("colorHex should not be null for ${word.id}", word.colorHex)
        }

        // Verify specific color values
        val colorMap = allWords.associate { it.id to it.colorHex }
        assertEquals("#FF0000", colorMap["color_red"])
        assertEquals("#0000FF", colorMap["color_blue"])
        assertEquals("#FFD700", colorMap["color_yellow"])
        assertEquals("#00AA00", colorMap["color_green"])
        assertEquals("#FF8C00", colorMap["color_orange"])
        assertEquals("#800080", colorMap["color_purple"])
        assertEquals("#FF69B4", colorMap["color_pink"])
        assertEquals("#FFFFFF", colorMap["color_white"])
    }

    @Test
    fun `all eight color words have correct Hindi, English, and transliteration`() {
        val lesson = BundledLessonDataSource.parseLessonsFromJson(colorsLessonJson).first()
        val wordById = lesson.allWords.associateBy { it.id }

        // Batch 0
        with(wordById["color_red"]!!) {
            assertEquals("लाल", hindiWord)
            assertEquals("laal", hindiTransliteration)
            assertEquals("Red", englishWord)
        }
        with(wordById["color_blue"]!!) {
            assertEquals("नीला", hindiWord)
            assertEquals("neela", hindiTransliteration)
            assertEquals("Blue", englishWord)
        }
        with(wordById["color_yellow"]!!) {
            assertEquals("पीला", hindiWord)
            assertEquals("peela", hindiTransliteration)
            assertEquals("Yellow", englishWord)
        }
        with(wordById["color_green"]!!) {
            assertEquals("हरा", hindiWord)
            assertEquals("hara", hindiTransliteration)
            assertEquals("Green", englishWord)
        }

        // Batch 1
        with(wordById["color_orange"]!!) {
            assertEquals("नारंगी", hindiWord)
            assertEquals("narangi", hindiTransliteration)
            assertEquals("Orange", englishWord)
        }
        with(wordById["color_purple"]!!) {
            assertEquals("बैंगनी", hindiWord)
            assertEquals("baingani", hindiTransliteration)
            assertEquals("Purple", englishWord)
        }
        with(wordById["color_pink"]!!) {
            assertEquals("गुलाबी", hindiWord)
            assertEquals("gulabi", hindiTransliteration)
            assertEquals("Pink", englishWord)
        }
        with(wordById["color_white"]!!) {
            assertEquals("सफ़ेद", hindiWord)
            assertEquals("safed", hindiTransliteration)
            assertEquals("White", englishWord)
        }
    }

    @Test
    fun `words have correct audio and image resource names`() {
        val lesson = BundledLessonDataSource.parseLessonsFromJson(colorsLessonJson).first()
        val wordById = lesson.allWords.associateBy { it.id }

        assertEquals("audio_laal", wordById["color_red"]!!.audioResName)
        assertEquals("img_color_red", wordById["color_red"]!!.imageResName)
        assertEquals("audio_safed", wordById["color_white"]!!.audioResName)
        assertEquals("img_color_white", wordById["color_white"]!!.imageResName)
    }

    @Test
    fun `colorHex is null when not provided in JSON`() {
        val jsonWithoutColor = """
        {
          "lessons": [
            {
              "id": "animals",
              "titleHindi": "जानवर",
              "titleEnglish": "Animals",
              "levelNumber": 1,
              "orderInLevel": 1,
              "stickerRewardId": "sticker_animals",
              "iconResName": "ic_lesson_animals",
              "gameTypes": ["I_SPY"],
              "batches": [
                {
                  "batchIndex": 0,
                  "words": [
                    {
                      "id": "animal_dog",
                      "hindiWord": "कुत्ता",
                      "hindiTransliteration": "kutta",
                      "englishWord": "Dog",
                      "audioResName": "audio_kutta",
                      "imageResName": "img_animal_dog"
                    }
                  ]
                }
              ]
            }
          ]
        }
        """.trimIndent()

        val lessons = BundledLessonDataSource.parseLessonsFromJson(jsonWithoutColor)
        assertNull(lessons.first().allWords.first().colorHex)
    }
}
