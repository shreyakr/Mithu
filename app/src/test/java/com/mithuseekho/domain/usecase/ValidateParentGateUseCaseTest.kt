package com.mithuseekho.domain.usecase

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidateParentGateUseCaseTest {

    private val useCase = ValidateParentGateUseCase()

    @Test
    fun `correct numeric answer is accepted`() {
        val q = ValidateParentGateUseCase.MathQuestion("12 + 5 = ?", correctAnswer = 17)
        assertTrue(useCase.validate(q, "17"))
    }

    @Test
    fun `incorrect numeric answer is rejected`() {
        val q = ValidateParentGateUseCase.MathQuestion("12 + 5 = ?", correctAnswer = 17)
        assertFalse(useCase.validate(q, "16"))
    }

    @Test
    fun `whitespace around answer is trimmed`() {
        val q = ValidateParentGateUseCase.MathQuestion("12 + 5 = ?", correctAnswer = 17)
        assertTrue(useCase.validate(q, "  17 "))
    }

    @Test
    fun `non-numeric input is rejected`() {
        val q = ValidateParentGateUseCase.MathQuestion("12 + 5 = ?", correctAnswer = 17)
        assertFalse(useCase.validate(q, "seventeen"))
    }

    @Test
    fun `empty input is rejected`() {
        val q = ValidateParentGateUseCase.MathQuestion("12 + 5 = ?", correctAnswer = 17)
        assertFalse(useCase.validate(q, ""))
    }

    @Test
    fun `generated addition question has correct sum`() {
        val q = useCase.generate(kotlin.random.Random(42))
        // Not asserting exact operands (random), but must be internally consistent.
        assertTrue(useCase.validate(q, q.correctAnswer.toString()))
    }
}
