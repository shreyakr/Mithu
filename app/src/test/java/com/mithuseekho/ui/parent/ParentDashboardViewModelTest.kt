package com.mithuseekho.ui.parent

import com.mithuseekho.domain.model.ChildProgress
import com.mithuseekho.domain.model.GameType
import com.mithuseekho.domain.model.Lesson
import com.mithuseekho.domain.model.LessonBatch
import com.mithuseekho.domain.model.LessonProgress
import com.mithuseekho.domain.model.LessonWord
import com.mithuseekho.domain.model.WordMastery
import com.mithuseekho.domain.model.WordProgress
import com.mithuseekho.domain.repository.LessonRepository
import com.mithuseekho.domain.repository.ProgressRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ParentDashboardViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var lessonRepo: FakeLessonRepository
    private lateinit var progressRepo: FakeProgressRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        lessonRepo = FakeLessonRepository()
        progressRepo = FakeProgressRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `computes totals and mastery counts`() = runTest {
        lessonRepo.lessons = listOf(lesson("colors"), lesson("fruits"))
        progressRepo.child = ChildProgress(completedLessonIds = setOf("colors"))
        progressRepo.byMastery = mapOf(
            WordMastery.NEW to listOf(WordProgress("a", "colors")),
            WordMastery.LEARNING to listOf(WordProgress("b", "colors"), WordProgress("c", "colors")),
            WordMastery.KNOWN to listOf(WordProgress("d", "colors"))
        )

        val vm = ParentDashboardViewModel(lessonRepo, progressRepo)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertEquals(2, state.totalLessons)
        assertEquals(1, state.completedLessons)
        assertEquals(1, state.newCount)
        assertEquals(2, state.learningCount)
        assertEquals(1, state.knownCount)
    }

    @Test
    fun `empty state renders zeros`() = runTest {
        val vm = ParentDashboardViewModel(lessonRepo, progressRepo)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(0, state.totalLessons)
        assertEquals(0, state.completedLessons)
        assertEquals(0, state.knownCount)
    }

    @Test
    fun `bilingual toggle flips state`() = runTest {
        val vm = ParentDashboardViewModel(lessonRepo, progressRepo)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.bilingualModeEnabled)

        vm.toggleBilingualMode()
        assertTrue(vm.uiState.value.bilingualModeEnabled)

        vm.toggleBilingualMode()
        assertFalse(vm.uiState.value.bilingualModeEnabled)
    }

    private fun lesson(id: String) = Lesson(
        id = id,
        titleHindi = id,
        titleEnglish = id,
        levelNumber = 1,
        orderInLevel = 0,
        batches = listOf(LessonBatch(0, listOf(
            LessonWord("$id-w", "a", "a", "a", "a", "a", "#FF0000")
        ))),
        gameTypes = listOf(GameType.I_SPY),
        stickerRewardId = "sticker_$id",
        iconResName = "ic"
    )

    private class FakeLessonRepository : LessonRepository {
        var lessons: List<Lesson> = emptyList()
        override suspend fun getLessonsForLevel(levelNumber: Int) = lessons
        override suspend fun getLesson(lessonId: String) = lessons.firstOrNull { it.id == lessonId }
        override suspend fun getTotalLessonCount(): Int = lessons.size
    }

    private class FakeProgressRepository : ProgressRepository {
        var child: ChildProgress = ChildProgress()
        var byMastery: Map<WordMastery, List<WordProgress>> = emptyMap()
        override suspend fun getLessonProgress(lessonId: String) = LessonProgress(lessonId)
        override suspend fun saveLessonProgress(progress: LessonProgress) {}
        override suspend fun getWordProgress(wordId: String, lessonId: String) =
            WordProgress(wordId, lessonId)
        override suspend fun getWordProgressForLesson(lessonId: String) = emptyList<WordProgress>()
        override suspend fun saveWordProgress(progress: WordProgress) {}
        override suspend fun getChildProgress() = child
        override suspend fun getWordsByMastery(mastery: WordMastery) =
            byMastery[mastery] ?: emptyList()
    }
}
