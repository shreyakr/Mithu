package com.mithuseekho.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.mithuseekho.ui.theme.CoralOrange
import com.mithuseekho.ui.theme.DialogShape
import com.mithuseekho.ui.theme.MithuGreen
import com.mithuseekho.ui.theme.MithuSeekhoTheme
import com.mithuseekho.ui.theme.PureWhite
import com.mithuseekho.ui.theme.SoftRed
import com.mithuseekho.ui.theme.WarmBrown
import com.mithuseekho.ui.theme.WarmBrownLight

private const val MAX_ATTEMPTS = 3
private const val MAX_INPUT_LENGTH = 3

/**
 * A parent-gate dialog that requires solving a random math problem.
 *
 * Generates a random addition or subtraction question that only an adult
 * would reasonably solve, preventing young children from accidentally
 * accessing parent-only areas. Uses a subdued, adult-friendly appearance.
 *
 * After [MAX_ATTEMPTS] incorrect answers, the dialog auto-dismisses.
 *
 * @param onSuccess Called when the correct answer is entered
 * @param onDismiss Called when the dialog is dismissed (tap outside or max attempts)
 */
@Composable
fun ParentGateDialog(
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    // Generate a random math question on first composition.
    // Uses `remember` (not `rememberSaveable`) because MathQuestion is not
    // Parcelable; a regenerated question on config change is acceptable here.
    val question = remember { generateMathQuestion() }

    var userInput by rememberSaveable { mutableStateOf("") }
    var attemptsRemaining by rememberSaveable { mutableIntStateOf(MAX_ATTEMPTS) }
    var showError by rememberSaveable { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = DialogShape,
            colors = CardDefaults.cardColors(
                containerColor = PureWhite
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = "Parent verification: solve the math problem"
                }
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Title — subdued, adult-friendly
                Text(
                    text = "Parent Verification",
                    style = MaterialTheme.typography.titleLarge,
                    color = WarmBrown
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Solve to continue",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmBrownLight
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Math question display
                Text(
                    text = question.displayText,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 36.sp
                    ),
                    color = WarmBrown,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Answer display
                Text(
                    text = userInput.ifEmpty { "?" },
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (showError) SoftRed else MithuGreen,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                if (showError) {
                    Text(
                        text = "Incorrect ($attemptsRemaining left)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftRed,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Digit keypad (0-9 + delete + confirm)
                DigitKeypad(
                    onDigit = { digit ->
                        if (userInput.length < MAX_INPUT_LENGTH) {
                            userInput += digit.toString()
                            showError = false
                        }
                    },
                    onDelete = {
                        if (userInput.isNotEmpty()) {
                            userInput = userInput.dropLast(1)
                            showError = false
                        }
                    },
                    onConfirm = {
                        val answer = userInput.toIntOrNull()
                        if (answer == question.correctAnswer) {
                            onSuccess()
                        } else {
                            attemptsRemaining--
                            showError = true
                            userInput = ""
                            if (attemptsRemaining <= 0) {
                                onDismiss()
                            }
                        }
                    }
                )
            }
        }
    }
}

/**
 * A simple digit keypad layout: rows of 1-3, 4-6, 7-9,
 * then delete/0/confirm on the bottom row.
 */
@Composable
private fun DigitKeypad(
    onDigit: (Int) -> Unit,
    onDelete: () -> Unit,
    onConfirm: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Rows 1-3, 4-6, 7-9
        for (rowStart in listOf(1, 4, 7)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (digit in rowStart until rowStart + 3) {
                    KeypadButton(
                        content = { Text(digit.toString(), style = MaterialTheme.typography.titleLarge) },
                        onClick = { onDigit(digit) },
                        contentDescription = "Digit $digit"
                    )
                }
            }
        }

        // Bottom row: delete, 0, confirm
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KeypadButton(
                content = {
                    // Use a simple "X" text instead of extended Backspace icon
                    Text(
                        text = "\u232B", // Unicode erase symbol
                        style = MaterialTheme.typography.titleLarge,
                        color = WarmBrown
                    )
                },
                onClick = onDelete,
                backgroundColor = WarmBrownLight.copy(alpha = 0.15f),
                contentDescription = "Delete"
            )
            KeypadButton(
                content = { Text("0", style = MaterialTheme.typography.titleLarge) },
                onClick = { onDigit(0) },
                contentDescription = "Digit 0"
            )
            KeypadButton(
                content = {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = PureWhite
                    )
                },
                onClick = onConfirm,
                backgroundColor = MithuGreen,
                contentColor = PureWhite,
                contentDescription = "Confirm"
            )
        }
    }
}

@Composable
private fun KeypadButton(
    content: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: androidx.compose.ui.graphics.Color = WarmBrownLight.copy(alpha = 0.08f),
    contentColor: androidx.compose.ui.graphics.Color = WarmBrown,
    contentDescription: String = ""
) {
    Box(
        modifier = modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .semantics {
                this.contentDescription = contentDescription
            },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Represents a math question for the parent gate.
 */
private data class MathQuestion(
    val displayText: String,
    val correctAnswer: Int
)

/**
 * Generates a random addition or subtraction question appropriate for adults.
 * Addition: two numbers where result is between 10 and 20.
 * Subtraction: result is always positive, operands between 5 and 20.
 */
private fun generateMathQuestion(): MathQuestion {
    val isAddition = Math.random() > 0.5
    return if (isAddition) {
        val a = (3..12).random()
        val b = (3..12).random()
        MathQuestion(
            displayText = "$a + $b = ?",
            correctAnswer = a + b
        )
    } else {
        val b = (3..9).random()
        val a = b + (3..9).random() // Ensures positive result
        MathQuestion(
            displayText = "$a - $b = ?",
            correctAnswer = a - b
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ParentGateDialogPreview() {
    MithuSeekhoTheme {
        ParentGateDialog(
            onSuccess = {},
            onDismiss = {}
        )
    }
}
