package com.mithuseekho.ui.play

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mithuseekho.domain.model.Sticker
import com.mithuseekho.domain.usecase.CompleteLessonUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Fires off [CompleteLessonUseCase] once when the Game Complete screen
 * opens, exposing the awarded sticker so the screen can reveal it.
 */
@HiltViewModel
class GameCompleteViewModel @Inject constructor(
    private val completeLesson: CompleteLessonUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    data class GameCompleteUiState(
        val isLoading: Boolean = true,
        val awardedSticker: Sticker? = null
    )

    private val _uiState = MutableStateFlow(GameCompleteUiState())
    val uiState: StateFlow<GameCompleteUiState> = _uiState.asStateFlow()

    private val lessonId: String = savedStateHandle.get<String>(ARG_LESSON_ID)
        ?: error("Game Complete requires a lessonId nav argument")

    init {
        viewModelScope.launch {
            val result = completeLesson.invoke(lessonId)
            _uiState.update {
                it.copy(isLoading = false, awardedSticker = result.awardedSticker)
            }
        }
    }

    companion object {
        internal const val ARG_LESSON_ID = "lessonId"
    }
}
