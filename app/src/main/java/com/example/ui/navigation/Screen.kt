package com.example.ui.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Onboarding : Screen("onboarding")
    object Home : Screen("home")
    object Scanner : Screen("scanner")
    object AnalysisLoading : Screen("analysis_loading")
    object AnalysisResult : Screen("analysis_result/{analysisId}") {
        fun createRoute(analysisId: String) = "analysis_result/$analysisId"
    }
    object Chat : Screen("chat")
    object Premium : Screen("premium")
    object Profile : Screen("profile")
    object Auth : Screen("auth")
    object AdminPanel : Screen("admin_panel")
}
