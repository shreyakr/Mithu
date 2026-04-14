package com.mithuseekho.animation

/**
 * Manages silly/fun Mithu moments that play between lesson batches.
 *
 * These micro-animations add personality and delight: Mithu sneezes,
 * dozes off, does a spin, etc. They break up the learning flow with
 * joyful surprises that keep young learners engaged.
 *
 * The moments are dealt out like a shuffled deck — no moment repeats
 * until every moment has played once. This prevents a child from
 * seeing the same gag twice in a row while still feeling random.
 *
 * Usage:
 * ```kotlin
 * val moments = SillyMithuMoments()
 * val nextMoment = moments.getNextMoment()
 * // Play the corresponding animation for nextMoment
 * ```
 */
class SillyMithuMoments {

    /**
     * Individual silly moments Mithu can perform.
     * Each has a human-readable [description] used for accessibility
     * and debugging.
     */
    enum class SillyMoment(val description: String) {
        SNEEZE("Mithu sneezes — feathers fly!"),
        SPIN("Mithu does a dizzy spin"),
        HICCUP("Mithu gets the hiccups"),
        SLEEP_WAKE("Mithu dozes off then jolts awake"),
        HEAD_TILT("Mithu tilts head curiously"),
        WING_STRETCH("Mithu stretches wings wide"),
        BLINK_BLINK("Mithu does exaggerated blinks"),
        DANCE_WIGGLE("Mithu does a little wiggle dance")
    }

    private val allMoments = SillyMoment.entries.toList()
    private val remainingMoments = mutableListOf<SillyMoment>()

    /**
     * Returns the next silly moment, ensuring no repeats until all have played.
     *
     * When the deck is empty, it reshuffles all moments and starts again.
     * This guarantees variety — a child will see all 8 moments before
     * any moment repeats.
     */
    fun getNextMoment(): SillyMoment {
        if (remainingMoments.isEmpty()) {
            remainingMoments.addAll(allMoments.shuffled())
        }
        return remainingMoments.removeFirst()
    }

    /**
     * Resets the moment deck, causing the next [getNextMoment] call
     * to reshuffle from scratch. Useful when starting a new session.
     */
    fun reset() {
        remainingMoments.clear()
    }
}
