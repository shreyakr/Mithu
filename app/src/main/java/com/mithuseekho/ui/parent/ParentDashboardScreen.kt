package com.mithuseekho.ui.parent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mithuseekho.ui.components.BouncyButton
import com.mithuseekho.ui.theme.CreamWhite
import com.mithuseekho.ui.theme.MithuTypography
import com.mithuseekho.ui.theme.PureWhite
import com.mithuseekho.ui.theme.WarmBrown
import com.mithuseekho.ui.theme.WarmBrownLight

/**
 * Adult-facing dashboard. Intentionally less playful than the child
 * surfaces — clean cards, simple metrics, a single toggle.
 */
@Composable
fun ParentDashboardScreen(
    onBack: () -> Unit,
    viewModel: ParentDashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamWhite)
            .padding(20.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Parent Dashboard",
                style = MithuTypography.headlineLarge.copy(color = WarmBrown)
            )
            Spacer(Modifier.height(16.dp))

            MetricCard(
                title = "Lessons completed",
                primary = "${state.completedLessons} / ${state.totalLessons}"
            )
            Spacer(Modifier.height(12.dp))
            MetricCard(
                title = "Word mastery",
                primary = "${state.knownCount} known",
                secondary = "${state.learningCount} learning • ${state.newCount} new"
            )

            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(PureWhite)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Bilingual mode",
                    style = MithuTypography.titleMedium.copy(color = WarmBrown)
                )
                Switch(
                    checked = state.bilingualModeEnabled,
                    onCheckedChange = { viewModel.toggleBilingualMode() }
                )
            }

            Spacer(Modifier.weight(1f))
            BouncyButton(text = "Back", onClick = onBack)
        }
    }
}

@Composable
private fun MetricCard(title: String, primary: String, secondary: String? = null) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MithuTypography.titleMedium.copy(color = WarmBrownLight)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = primary,
                style = MithuTypography.headlineMedium.copy(
                    color = WarmBrown,
                    fontWeight = FontWeight.SemiBold
                )
            )
            if (secondary != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = secondary,
                    style = MithuTypography.bodyMedium.copy(color = WarmBrownLight)
                )
            }
        }
    }
}
