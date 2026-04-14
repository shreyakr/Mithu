package com.mithuseekho.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.domain.repository.LessonRepository
import com.mithuseekho.domain.repository.ProgressRepository
import com.mithuseekho.domain.repository.StickerRepository
import com.mithuseekho.ui.components.LessonNode
import com.mithuseekho.ui.components.LessonNodeState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the Home Screen.
 *
 * Loads lesson nodes for the current level, maps them to their visual state
 * (LOCKED, CURRENT, COMPLETED) based on child progress, and manages
 * Mithu's mood transitions triggered by user interactions.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val lessonRepository: LessonRepository,
    private val progressRepository: ProgressRepository,
    private val stickerRepository: StickerRepository
) : ViewModel() {

    /**
     * UI state for the home screen.
     *
     * @param lessonNodes Lesson tree nodes with visual states for rendering.
     * @param mithuMood Current mood of Mithu — drives character animation.
     * @param totalStickers Number of stickers earned, shown in the sticker badge.
     * @param totalStickerSlots Total sticker slots available (for "X / Y" display).
     * @param showParentGate Whether the parent gate dialog is visible.
     * @param isLoading True while initial data is being fetched.
     */
    data class HomeUiState(
        val lessonNodes: List<LessonNode> = emptyList(),
        val mithuMood: MithuMood = MithuMood.IDLE,
        val totalStickers: Int = 0,
        val totalStickerSlots: Int = 6,
        val showParentGate: Boolean = false,
        val isLoading: Boolean = true
    )

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadHomeData()
    }

    /**
     * Loads lessons for level 1, child progress, and sticker data,
     * then maps each lesson to its visual node state.
     */
    internal fun loadHomeData() {
        viewModelScope.launch {
            val lessons = lessonRepository.getLessonsForLevel(1)
            val childProgress = progressRepository.getChildProgress()
            val stickerBook = stickerRepository.getStickerBook()

            val nodes = lessons.map { lesson ->
                LessonNode(
                    lessonId = lesson.id,
                    title = lesson.titleHindi,
                    iconResName = lesson.iconResName,
                    state = when {
                        childProgress.isLessonCompleted(lesson.id) -> LessonNodeState.COMPLETED
                        childProgress.isLessonUnlocked(lesson.id, lessons) -> LessonNodeState.CURRENT
                        else -> LessonNodeState.LOCKED
                    }
                )
            }

            _uiState.value = HomeUiState(
                lessonNodes = nodes,
                mithuMood = MithuMood.HAPPY,
                totalStickers = stickerBook.earnedCount,
                totalStickerSlots = stickerBook.totalSlots,
                isLoading = false
            )
        }
    }

    /** Shows the parent gate dialog (triggered by long-pressing Mithu). */
    fun onParentGateRequested() {
        _uiState.update { it.copy(showParentGate = true) }
    }

    /** Dismisses the parent gate dialog without navigating. */
    fun onParentGateDismissed() {
        _uiState.update { it.copy(showParentGate = false) }
    }

    /**
     * Handles tapping Mithu on the home screen.
     * Briefly changes mood to EXCITED for a fun reaction, then returns to HAPPY.
     */
    fun onMithuTapped() {
        _uiState.update { it.copy(mithuMood = MithuMood.EXCITED) }
        viewModelScope.launch {
            delay(MITHU_REACTION_DURATION_MS)
            _uiState.update { it.copy(mithuMood = MithuMood.HAPPY) }
        }
    }

    /**
     * Handles tapping a locked lesson node.
     * Mithu shows an encouraging mood briefly to indicate the lesson isn't available yet.
     */
    fun onLockedLessonTapped() {
        _uiState.update { it.copy(mithuMood = MithuMood.ENCOURAGING) }
        viewModelScope.launch {
            delay(MITHU_REACTION_DURATION_MS)
            _uiState.update { it.copy(mithuMood = MithuMood.HAPPY) }
        }
    }

    companion object {
        /** How long Mithu's reaction mood lasts before reverting to HAPPY. */
        internal const val MITHU_REACTION_DURATION_MS = 2000L
    }
}
