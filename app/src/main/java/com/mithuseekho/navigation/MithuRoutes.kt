package com.mithuseekho.navigation

/**
 * All navigation routes in the Mithu Seekho app.
 *
 * The lesson flow follows a strict linear progression:
 * Home -> OpeningRitual -> Learn -> Practice -> ISpy -> ColorSort -> GameComplete -> ClosingRitual -> Home
 *
 * Each lesson-scoped route accepts a lessonId argument to identify which lesson
 * content to load. Non-lesson screens (StickerBook, ParentDashboard) are standalone.
 */
sealed class MithuRoutes(val route: String) {

    /** The home screen showing Mithu's Tree with lesson nodes. */
    object Home : MithuRoutes("home")

    /** Greeting ritual before a lesson begins. Mithu welcomes the child. */
    object OpeningRitual : MithuRoutes("opening_ritual/{lessonId}") {
        fun createRoute(lessonId: String) = "opening_ritual/$lessonId"
    }

    /** Learn phase — Mithu introduces new Hindi words with audio and visuals. */
    object LearnPhase : MithuRoutes("learn/{lessonId}") {
        fun createRoute(lessonId: String) = "learn/$lessonId"
    }

    /** Practice phase — child practices recognizing words. */
    object PracticePhase : MithuRoutes("practice/{lessonId}") {
        fun createRoute(lessonId: String) = "practice/$lessonId"
    }

    /** I Spy game — tap the correct image matching the spoken Hindi word. */
    object ISpyGame : MithuRoutes("ispy/{lessonId}") {
        fun createRoute(lessonId: String) = "ispy/$lessonId"
    }

    /** Color Sort game — drag items into the correct color bucket. */
    object ColorSortGame : MithuRoutes("colorsort/{lessonId}") {
        fun createRoute(lessonId: String) = "colorsort/$lessonId"
    }

    /** Celebration screen shown after completing all games for a lesson. */
    object GameComplete : MithuRoutes("game_complete/{lessonId}") {
        fun createRoute(lessonId: String) = "game_complete/$lessonId"
    }

    /** Closing ritual — Mithu says goodbye and awards a sticker. */
    object ClosingRitual : MithuRoutes("closing_ritual/{lessonId}") {
        fun createRoute(lessonId: String) = "closing_ritual/$lessonId"
    }

    /** The child's sticker collection. */
    object StickerBook : MithuRoutes("sticker_book")

    /** Parent-only dashboard with progress details (behind parent gate). */
    object ParentDashboard : MithuRoutes("parent_dashboard")
}
