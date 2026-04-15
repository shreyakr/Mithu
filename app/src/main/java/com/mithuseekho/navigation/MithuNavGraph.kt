package com.mithuseekho.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.ui.components.BouncyButton
import com.mithuseekho.ui.components.MithuCharacter
import com.mithuseekho.ui.home.HomeScreen
import com.mithuseekho.ui.learn.LearnPhaseScreen
import com.mithuseekho.ui.parent.ParentDashboardScreen
import com.mithuseekho.ui.play.GameCompleteScreen
import com.mithuseekho.ui.play.colorsort.ColorSortGameScreen
import com.mithuseekho.ui.play.ispy.ISpyGameScreen
import com.mithuseekho.ui.practice.PracticePhaseScreen
import com.mithuseekho.ui.ritual.ClosingRitualScreen
import com.mithuseekho.ui.ritual.OpeningRitualScreen
import com.mithuseekho.ui.stickerbook.StickerBookScreen
import com.mithuseekho.ui.theme.CreamWhite
import com.mithuseekho.ui.theme.MithuTypography

private const val ARG_LESSON_ID = "lessonId"

/**
 * The root navigation graph for Mithu Seekho.
 *
 * Wires all screens together following the lesson flow:
 * Home -> Opening -> Learn -> Practice -> ISpy -> ColorSort -> GameComplete -> Closing -> Home
 *
 * Screens not yet implemented use [PlaceholderScreen] with a "Next" button
 * so the full navigation flow can be tested end-to-end.
 *
 * @param navController The NavHostController managing back stack and navigation.
 * @param modifier Optional modifier applied to the NavHost container.
 */
@Composable
fun MithuNavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = MithuRoutes.Home.route,
        modifier = modifier
    ) {
        // -- Home Screen ----------------------------------------------------------
        composable(MithuRoutes.Home.route) {
            HomeScreen(
                onLessonTap = { lessonId ->
                    navController.navigate(MithuRoutes.OpeningRitual.createRoute(lessonId))
                },
                onParentDashboard = {
                    navController.navigate(MithuRoutes.ParentDashboard.route)
                },
                onStickerBook = {
                    navController.navigate(MithuRoutes.StickerBook.route)
                }
            )
        }

        // -- Opening Ritual -------------------------------------------------------
        composable(
            route = MithuRoutes.OpeningRitual.route,
            arguments = listOf(navArgument(ARG_LESSON_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val lessonId = backStackEntry.arguments?.getString(ARG_LESSON_ID)
                ?: return@composable
            OpeningRitualScreen(
                lessonId = lessonId,
                onRitualComplete = {
                    navController.navigate(MithuRoutes.LearnPhase.createRoute(lessonId)) {
                        popUpTo(MithuRoutes.OpeningRitual.route) { inclusive = true }
                    }
                }
            )
        }

        // -- Learn Phase ----------------------------------------------------------
        composable(
            route = MithuRoutes.LearnPhase.route,
            arguments = listOf(navArgument(ARG_LESSON_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val lessonId = backStackEntry.arguments?.getString(ARG_LESSON_ID)
                ?: return@composable
            LearnPhaseScreen(
                onLearnPhaseComplete = {
                    navController.navigate(MithuRoutes.PracticePhase.createRoute(lessonId)) {
                        popUpTo(MithuRoutes.LearnPhase.route) { inclusive = true }
                    }
                }
            )
        }

        // -- Practice Phase -------------------------------------------------------
        composable(
            route = MithuRoutes.PracticePhase.route,
            arguments = listOf(navArgument(ARG_LESSON_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val lessonId = backStackEntry.arguments?.getString(ARG_LESSON_ID)
                ?: return@composable
            PracticePhaseScreen(
                onPracticeComplete = {
                    navController.navigate(MithuRoutes.ISpyGame.createRoute(lessonId)) {
                        popUpTo(MithuRoutes.PracticePhase.route) { inclusive = true }
                    }
                }
            )
        }

        // -- I Spy Game -----------------------------------------------------------
        composable(
            route = MithuRoutes.ISpyGame.route,
            arguments = listOf(navArgument(ARG_LESSON_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val lessonId = backStackEntry.arguments?.getString(ARG_LESSON_ID)
                ?: return@composable
            ISpyGameScreen(
                onGameComplete = {
                    navController.navigate(MithuRoutes.ColorSortGame.createRoute(lessonId)) {
                        popUpTo(MithuRoutes.ISpyGame.route) { inclusive = true }
                    }
                }
            )
        }

        // -- Color Sort Game ------------------------------------------------------
        composable(
            route = MithuRoutes.ColorSortGame.route,
            arguments = listOf(navArgument(ARG_LESSON_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val lessonId = backStackEntry.arguments?.getString(ARG_LESSON_ID)
                ?: return@composable
            ColorSortGameScreen(
                onGameComplete = {
                    navController.navigate(MithuRoutes.GameComplete.createRoute(lessonId)) {
                        popUpTo(MithuRoutes.ColorSortGame.route) { inclusive = true }
                    }
                }
            )
        }

        // -- Game Complete --------------------------------------------------------
        composable(
            route = MithuRoutes.GameComplete.route,
            arguments = listOf(navArgument(ARG_LESSON_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val lessonId = backStackEntry.arguments?.getString(ARG_LESSON_ID)
                ?: return@composable
            GameCompleteScreen(
                onGameCompleteFinished = {
                    navController.navigate(MithuRoutes.ClosingRitual.createRoute(lessonId)) {
                        popUpTo(MithuRoutes.GameComplete.route) { inclusive = true }
                    }
                }
            )
        }

        // -- Closing Ritual -------------------------------------------------------
        composable(
            route = MithuRoutes.ClosingRitual.route,
            arguments = listOf(navArgument(ARG_LESSON_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val lessonId = backStackEntry.arguments?.getString(ARG_LESSON_ID)
                ?: return@composable
            ClosingRitualScreen(
                lessonId = lessonId,
                onRitualComplete = {
                    navController.navigate(MithuRoutes.Home.route) {
                        popUpTo(MithuRoutes.Home.route) { inclusive = true }
                    }
                }
            )
        }

        // -- Sticker Book ---------------------------------------------------------
        composable(MithuRoutes.StickerBook.route) {
            StickerBookScreen(onBack = { navController.popBackStack() })
        }

        // -- Parent Dashboard -----------------------------------------------------
        composable(MithuRoutes.ParentDashboard.route) {
            ParentDashboardScreen(onBack = { navController.popBackStack() })
        }
    }
}

/**
 * Temporary placeholder screen for unimplemented routes.
 *
 * Shows the screen name with Mithu in IDLE mood and a "Next" button
 * to continue the flow. This allows end-to-end navigation testing
 * before all screens are built.
 */
@Composable
private fun PlaceholderScreen(title: String, onNext: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamWhite),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MithuCharacter(mood = MithuMood.IDLE, size = 100.dp)
            Spacer(modifier = Modifier.height(24.dp))
            Text(text = title, style = MithuTypography.headlineMedium)
            Spacer(modifier = Modifier.height(24.dp))
            BouncyButton(onClick = onNext, text = "Next")
        }
    }
}
