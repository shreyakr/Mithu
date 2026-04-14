package com.mithuseekho.ui.play.colorsort

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mithuseekho.audio.AudioCue
import com.mithuseekho.audio.AudioCueManager
import com.mithuseekho.audio.AudioCueSequence
import com.mithuseekho.audio.AudioResources
import com.mithuseekho.domain.model.Lesson
import com.mithuseekho.domain.model.LessonWord
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.domain.repository.LessonRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

/**
 * Drives the Color Sort drag-and-drop game: one colored item at a
 * time appears at the top of the screen; the child drags it onto the
 * matching bucket from a row of 4. Correct drops advance the queue;
 * wrong drops are gently rejected (item springs back) with no
 * penalty. After the queue is cleared the game completes.
 */
@HiltViewModel
class ColorSortGameViewModel @Inject constructor(
    private val lessonRepository: LessonRepository,
    private val audioCueManager: AudioCueManager,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    enum class GamePhase {
        LOADING, PLAYING, ITEM_CORRECT, COMPLETE, ERROR
    }

    /** A color bucket the child can drop items into. */
    data class BucketSlot(
        val id: String,
        val wordId: String,
        val hindiWord: String,
        val colorHex: String
    )

    /** A single colored item to be sorted. */
    data class QueueItem(
        val id: String,
        val wordId: String,
        val colorHex: String
    )

    data class ColorSortUiState(
        val phase: GamePhase = GamePhase.LOADING,
        val buckets: List<BucketSlot> = emptyList(),
        val queue: List<QueueItem> = emptyList(),
        val currentItemIndex: Int = 0,
        val lastCorrectBucketId: String? = null,
        val lastWrongBucketId: String? = null,
        val mithuMood: MithuMood = MithuMood.HAPPY,
        val isComplete: Boolean = false
    ) {
        val currentItem: QueueItem?
            get() = queue.getOrNull(currentItemIndex)
        val itemsPlaced: Int
            get() = currentItemIndex
        val totalItems: Int
            get() = queue.size
    }

    private val _uiState = MutableStateFlow(ColorSortUiState())
    val uiState: StateFlow<ColorSortUiState> = _uiState.asStateFlow()

    private val lessonId: String = savedStateHandle.get<String>(ARG_LESSON_ID)
        ?: error("Color Sort requires a lessonId nav argument")

    init {
        viewModelScope.launch { startGame() }
    }

    private suspend fun startGame() {
        val lesson = lessonRepository.getLesson(lessonId)
        if (lesson == null) {
            _uiState.update { it.copy(phase = GamePhase.ERROR) }
            return
        }

        val buckets = buildBuckets(lesson)
        if (buckets.isEmpty()) {
            _uiState.update { it.copy(phase = GamePhase.ERROR) }
            return
        }
        val queue = buildQueue(buckets)

        _uiState.update {
            it.copy(
                phase = GamePhase.PLAYING,
                buckets = buckets,
                queue = queue,
                currentItemIndex = 0,
                mithuMood = MithuMood.HAPPY
            )
        }

        playCurrentItemAudio()
    }

    private fun buildBuckets(lesson: Lesson): List<BucketSlot> {
        val batchZero = lesson.batches.firstOrNull()?.words ?: return emptyList()
        return batchZero.map { word ->
            BucketSlot(
                id = "bucket_${word.id}",
                wordId = word.id,
                hindiWord = word.hindiWord,
                colorHex = word.colorHex ?: "#CCCCCC"
            )
        }
    }

    /**
     * Builds the sorting queue. Guarantees every bucket color appears
     * at least once, then fills remaining slots with a seeded-random
     * draw from the same bucket set.
     */
    private fun buildQueue(buckets: List<BucketSlot>): List<QueueItem> {
        val random = Random(QUEUE_SEED)
        val bucketWords = buckets.map { BucketRef(it.wordId, it.colorHex) }

        val items = mutableListOf<BucketRef>()
        items.addAll(bucketWords)                                          // guarantee coverage
        repeat(QUEUE_LENGTH - bucketWords.size) {
            items.add(bucketWords.random(random))
        }
        items.shuffle(random)

        return items.mapIndexed { index, ref ->
            QueueItem(
                id = "item_${index}_${ref.wordId}",
                wordId = ref.wordId,
                colorHex = ref.colorHex
            )
        }
    }

    private fun playCurrentItemAudio() {
        val word = _uiState.value.currentItem ?: return
        viewModelScope.launch {
            audioCueManager.playSequence(
                AudioCueSequence(
                    cues = listOf(
                        AudioCue.Play(AudioResources.getWordAudio(word.wordId), "item color")
                    ),
                    label = "color-sort-${word.wordId}"
                )
            )
        }
    }

    /**
     * Called by the screen after hit-testing a drag release.
     *
     * @param bucketId the id of the bucket under the drop point, or
     *   null if the item was released outside any bucket (screen
     *   animates it back to origin, no-op here).
     */
    fun onItemDropped(bucketId: String?) {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING) return
        val currentItem = state.currentItem ?: return
        if (bucketId == null) return

        val bucket = state.buckets.firstOrNull { it.id == bucketId } ?: return
        if (bucket.wordId == currentItem.wordId) {
            handleCorrectDrop(bucket)
        } else {
            handleWrongDrop(bucket)
        }
    }

    private fun handleCorrectDrop(bucket: BucketSlot) {
        _uiState.update {
            it.copy(
                phase = GamePhase.ITEM_CORRECT,
                mithuMood = MithuMood.CELEBRATING,
                lastCorrectBucketId = bucket.id,
                lastWrongBucketId = null
            )
        }
        viewModelScope.launch {
            delay(ITEM_CORRECT_HOLD_MS)
            advanceQueue()
        }
    }

    private fun handleWrongDrop(bucket: BucketSlot) {
        _uiState.update { it.copy(lastWrongBucketId = bucket.id) }
        viewModelScope.launch {
            delay(WRONG_DROP_WOBBLE_MS)
            _uiState.update {
                if (it.lastWrongBucketId == bucket.id) it.copy(lastWrongBucketId = null) else it
            }
        }
    }

    private fun advanceQueue() {
        val state = _uiState.value
        val nextIndex = state.currentItemIndex + 1
        if (nextIndex >= state.queue.size) {
            _uiState.update {
                it.copy(
                    phase = GamePhase.COMPLETE,
                    mithuMood = MithuMood.CELEBRATING,
                    lastCorrectBucketId = null,
                    isComplete = true
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    phase = GamePhase.PLAYING,
                    currentItemIndex = nextIndex,
                    mithuMood = MithuMood.HAPPY,
                    lastCorrectBucketId = null
                )
            }
            playCurrentItemAudio()
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioCueManager.stop()
    }

    private data class BucketRef(val wordId: String, val colorHex: String)

    companion object {
        internal const val ARG_LESSON_ID = "lessonId"
        internal const val QUEUE_LENGTH = 6

        /** How long (ms) the ITEM_CORRECT state lingers before the next item. */
        internal const val ITEM_CORRECT_HOLD_MS = 1500L

        /** How long (ms) a wrong bucket stays flagged for wobble feedback. */
        internal const val WRONG_DROP_WOBBLE_MS = 500L

        private const val QUEUE_SEED = 20260414L
    }
}
