package com.mithuseekho.ui.stickerbook

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.ui.components.BouncyButton
import com.mithuseekho.ui.components.MithuCharacter
import com.mithuseekho.ui.components.StickerSlot
import com.mithuseekho.ui.theme.CreamWhite
import com.mithuseekho.ui.theme.MithuTypography
import com.mithuseekho.ui.theme.SkyBluePale
import com.mithuseekho.ui.theme.WarmBrown

/**
 * Grid of every sticker the child has earned. Placeholder slots for
 * stickers not yet earned so the collection feels like a book to fill.
 */
@Composable
fun StickerBookScreen(
    onBack: () -> Unit,
    viewModel: StickerBookViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val book = uiState.book

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SkyBluePale.copy(alpha = 0.5f), CreamWhite)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MithuCharacter(mood = MithuMood.HAPPY, size = 100.dp)
            Spacer(Modifier.height(12.dp))
            Text(
                text = "मिठू का किताब",
                style = MithuTypography.headlineLarge.copy(color = WarmBrown),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(8.dp)
            ) {
                val owned = book.stickers.associateBy { it.lessonId }
                val totalSlots = book.totalSlots
                items(totalSlots) { index ->
                    val sticker = book.stickers.getOrNull(index)
                    Box(
                        modifier = Modifier.size(100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        StickerSlot(sticker = sticker, isNew = sticker?.isNew == true)
                    }
                    // owned map kept for future lookups
                    @Suppress("UNUSED_VARIABLE") val unused = owned
                }
            }

            Spacer(Modifier.height(16.dp))
            BouncyButton(text = "वापस", onClick = onBack)
        }
    }
}
