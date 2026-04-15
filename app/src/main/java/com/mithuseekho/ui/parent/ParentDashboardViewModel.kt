package com.mithuseekho.ui.parent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mithuseekho.domain.model.Lesson
import com.mithuseekho.domain.model.WordMastery
import com.mithuseekho.domain.repository.LessonRepository
import com.mithuseekho.domain.repository.ProgressRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Loads the parent-facing view of the child's progress: lessons
 * completed, word-mastery breakdown, and a bilingual-mode toggle
 * (in-memory only for MVP — no persistence).
 */
@HiltViewModel
class ParentDashboardViewModel @Inject constructor(
    private val lessonRepository: LessonRepository,
    private val progressRepository: ProgressRepository
) : ViewModel() {

    data class ParentDashboardUiState(
        val isLoading: Boolean = true,
        val totalLessons: Int = 0,
        val completedLessons: Int = 0,
        val newCount: Int = 0,
        val learningCount: Int = 0,
        val knownCount: Int = 0,
        val bilingualModeEnabled: Boolean = false
    )

    private val _uiState = MutableStateFlow(ParentDashboardUiState())
    val uiState: StateFlow<ParentDashboardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val lessons = loadAllLessons()
        val child = progressRepository.getChildProgress()

        val new = progressRepository.getWordsByMastery(WordMastery.NEW).size
        val learning = progressRepository.getWordsByMastery(WordMastery.LEARNING).size
        val known = progressRepository.getWordsByMastery(WordMastery.KNOWN).size

        _uiState.update {
            it.copy(
                isLoading = false,
                totalLessons = lessons.size,
                completedLessons = child.completedLessonIds.size,
                newCount = new,
                learningCount = learning,
                knownCount = known
            )
        }
    }

    private suspend fun loadAllLessons(): List<Lesson> {
        // MVP: single level (Level 1). Extend to a level-agnostic aggregate later.
        return lessonRepository.getLessonsForLevel(1)
    }

    fun toggleBilingualMode() {
        _uiState.update { it.copy(bilingualModeEnabled = !it.bilingualModeEnabled) }
    }
}
