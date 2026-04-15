package com.mithuseekho.domain.usecase

import javax.inject.Inject
import kotlin.random.Random

/**
 * Generates and validates the simple math question used by the parent
 * gate. Keeps the operands small enough to be obvious to an adult yet
 * unlikely to be solved by a preschooler (11..19 + 3..9, or 11..19 − 3..9).
 */
class ValidateParentGateUseCase @Inject constructor() {

    data class MathQuestion(
        val displayText: String,
        val correctAnswer: Int
    )

    /** Generates a new math question using the provided random source. */
    fun generate(random: Random = Random.Default): MathQuestion {
        val useAddition = random.nextBoolean()
        val a = random.nextInt(11, 20)
        val b = random.nextInt(3, 10)
        return if (useAddition) {
            MathQuestion(displayText = "$a + $b = ?", correctAnswer = a + b)
        } else {
            MathQuestion(displayText = "$a − $b = ?", correctAnswer = a - b)
        }
    }

    /**
     * Validates a user-entered answer against the expected question.
     * Trims input, rejects non-integer strings, and is strict on the
     * numeric equality (no tolerance).
     */
    fun validate(question: MathQuestion, rawInput: String): Boolean {
        val trimmed = rawInput.trim()
        val answer = trimmed.toIntOrNull() ?: return false
        return answer == question.correctAnswer
    }
}
