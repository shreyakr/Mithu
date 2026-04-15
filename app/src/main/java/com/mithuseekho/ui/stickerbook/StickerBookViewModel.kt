package com.mithuseekho.ui.stickerbook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mithuseekho.domain.model.StickerBook
import com.mithuseekho.domain.repository.StickerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Loads the child's sticker collection for display. Marks newly-earned
 * stickers as seen after they render so the "NEW!" badge clears on
 * the next visit.
 */
@HiltViewModel
class StickerBookViewModel @Inject constructor(
    private val stickerRepository: StickerRepository
) : ViewModel() {

    data class StickerBookUiState(
        val isLoading: Boolean = true,
        val book: StickerBook = StickerBook()
    )

    private val _uiState = MutableStateFlow(StickerBookUiState())
    val uiState: StateFlow<StickerBookUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val book = stickerRepository.getStickerBook()
            _uiState.update { it.copy(isLoading = false, book = book) }
            // Clear NEW badges after the first display
            book.stickers.filter { it.isNew }.forEach {
                stickerRepository.markStickerSeen(it.id)
            }
        }
    }
}
