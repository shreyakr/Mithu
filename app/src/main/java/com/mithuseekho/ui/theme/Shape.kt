package com.mithuseekho.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val MithuShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

// Custom shapes for specific UI elements
val BubbleShape = RoundedCornerShape(50)        // Fully circular / pill shaped
val CardShape = RoundedCornerShape(24.dp)       // Lesson cards
val ButtonShape = RoundedCornerShape(20.dp)     // Bouncy buttons
val DialogShape = RoundedCornerShape(32.dp)     // Dialogs and overlays
