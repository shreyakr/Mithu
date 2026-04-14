package com.mithuseekho.animation

import com.mithuseekho.domain.model.MithuMood

/**
 * Represents the current visual state of Mithu the parrot.
 *
 * This data class bridges between the domain-level [MithuMood] and the actual
 * animation being displayed in the UI. The animation system reads this state
 * to determine which animation to play, whether a transition is in progress,
 * and how many times to loop.
 *
 * @param currentMood The mood that determines which animation plays.
 * @param isTransitioning Whether Mithu is mid-transition between moods.
 *   The UI can use this to apply crossfade or spring-based blending.
 * @param loopCount How many times the animation should loop.
 *   -1 means infinite looping (used for persistent moods like IDLE and SLEEPING).
 *   Positive values cause Mithu to return to IDLE after completing that many cycles.
 */
data class MithuAnimationState(
    val currentMood: MithuMood = MithuMood.IDLE,
    val isTransitioning: Boolean = false,
    val loopCount: Int = LOOP_INFINITE
) {
    companion object {
        /** Sentinel value indicating the animation should loop forever. */
        const val LOOP_INFINITE = -1
    }
}
