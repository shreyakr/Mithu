package com.mithuseekho.animation

import com.mithuseekho.domain.model.MithuMood
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Controls Mithu's animation state throughout the app.
 *
 * ViewModels call [setMood] to change Mithu's emotional state, and the UI
 * layer observes [animationState] to render the appropriate animation.
 * This controller handles the mapping from domain moods to animation
 * parameters like loop count and transition state.
 *
 * Loop count strategy:
 * - Persistent moods (IDLE, SLEEPING, HAPPY, THINKING, ENCOURAGING) loop forever
 *   because they represent ongoing emotional states.
 * - Momentary moods (CELEBRATING, DANCING, WAVING, SILLY, EXCITED) play a fixed
 *   number of times then auto-return to IDLE, because they represent reactions.
 *
 * Usage:
 * ```kotlin
 * val controller = MithuAnimationController()
 *
 * // In ViewModel
 * controller.setMood(MithuMood.CELEBRATING)
 *
 * // In Composable
 * val state by controller.animationState.collectAsState()
 * MithuCharacter(mood = state.currentMood)
 * ```
 */
class MithuAnimationController {

    private val _animationState = MutableStateFlow(MithuAnimationState())
    val animationState: StateFlow<MithuAnimationState> = _animationState.asStateFlow()

    /**
     * Sets Mithu's mood, triggering a transition to the new animation.
     *
     * The loop count is determined by the mood type — persistent moods loop
     * forever while reaction moods play a fixed number of times before
     * auto-returning to IDLE via [onAnimationComplete].
     */
    fun setMood(mood: MithuMood) {
        _animationState.value = MithuAnimationState(
            currentMood = mood,
            isTransitioning = true,
            loopCount = resolveLoopCount(mood)
        )
    }

    /**
     * Called by the UI when the spring transition into the new mood finishes.
     * Clears the [MithuAnimationState.isTransitioning] flag so the UI knows
     * the mood is fully settled.
     */
    fun onTransitionComplete() {
        _animationState.value = _animationState.value.copy(isTransitioning = false)
    }

    /**
     * Called by the UI when a finite-loop animation completes all its cycles.
     * Returns Mithu to IDLE so the character doesn't freeze on the last frame
     * of a reaction animation.
     */
    fun onAnimationComplete() {
        val currentState = _animationState.value
        if (currentState.loopCount > 0) {
            setMood(MithuMood.IDLE)
        }
    }

    /**
     * Determines how many times the animation should loop for a given mood.
     *
     * Persistent moods loop infinitely. Reaction moods play a set number
     * of times so they feel snappy rather than endless.
     */
    private fun resolveLoopCount(mood: MithuMood): Int = when (mood) {
        MithuMood.IDLE, MithuMood.SLEEPING -> MithuAnimationState.LOOP_INFINITE
        MithuMood.HAPPY, MithuMood.THINKING, MithuMood.ENCOURAGING -> MithuAnimationState.LOOP_INFINITE
        MithuMood.CELEBRATING, MithuMood.DANCING -> 3
        MithuMood.EXCITED -> 4
        MithuMood.WAVING -> 2
        MithuMood.SILLY -> 1
    }
}
