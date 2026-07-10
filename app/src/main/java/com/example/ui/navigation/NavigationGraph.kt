package com.example.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.ui.screens.*
import com.example.ui.theme.BrandGreenPrimary
import com.example.ui.theme.BrandLightBg
import com.example.ui.viewmodel.PlantiaViewModel

@Composable
fun MainAppLayout(
    viewModel: PlantiaViewModel,
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Hide bottom navigation on full-bleed utility screens
    val showBottomBar = currentRoute != null && 
            currentRoute != Screen.Splash.route && 
            currentRoute != Screen.Onboarding.route && 
            currentRoute != Screen.AnalysisLoading.route

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    modifier = Modifier.testTag("app_bottom_bar")
                ) {
                    val tabs = listOf(
                        Triple(Screen.Home.route, "Mon Jardin", Icons.Rounded.LocalFlorist),
                        Triple(Screen.Scanner.route, "Scanner", Icons.Rounded.PhotoCamera),
                        Triple(Screen.Chat.route, "Plante AI", Icons.Rounded.Chat),
                        Triple(Screen.Premium.route, "Premium", Icons.Rounded.WorkspacePremium),
                        Triple(Screen.Profile.route, "Profil", Icons.Rounded.AccountCircle)
                    )

                    tabs.forEach { (route, label, icon) ->
                        val isSelected = currentRoute == route || 
                                (route == Screen.Home.route && currentRoute?.startsWith("analysis_result") == true)
                        
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                if (currentRoute != route) {
                                    navController.navigate(route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(imageVector = icon, contentDescription = label) },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BrandGreenPrimary,
                                selectedTextColor = BrandGreenPrimary,
                                unselectedIconColor = Color.Gray,
                                unselectedTextColor = Color.Gray,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Splash.route,
            modifier = Modifier.padding(innerPadding),
            enterTransition = {
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            exitTransition = {
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            },
            popEnterTransition = {
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(350)
                ) + fadeIn(animationSpec = tween(350))
            },
            popExitTransition = {
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(350)
                ) + fadeOut(animationSpec = tween(350))
            }
        ) {
            composable(
                route = Screen.Splash.route,
                enterTransition = { fadeIn(animationSpec = tween(400)) },
                exitTransition = { fadeOut(animationSpec = tween(400)) }
            ) {
                SplashScreen(viewModel) { destination ->
                    navController.navigate(destination) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            }

            composable(
                route = Screen.Onboarding.route,
                enterTransition = { fadeIn(animationSpec = tween(400)) },
                exitTransition = { fadeOut(animationSpec = tween(400)) }
            ) {
                OnboardingScreen(viewModel) {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            }

            composable(Screen.Home.route) {
                HomeScreen(
                    viewModel = viewModel,
                    onNavigateToScan = { navController.navigate(Screen.Scanner.route) },
                    onNavigateToDetail = { id -> navController.navigate(Screen.AnalysisResult.createRoute(id)) },
                    onNavigateToPremium = { navController.navigate(Screen.Premium.route) },
                    onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                    onNavigateToLoading = { navController.navigate(Screen.AnalysisLoading.route) },
                    onNavigateToChat = { navController.navigate(Screen.Chat.route) }
                )
            }

            composable(Screen.Scanner.route) {
                ScannerScreen(
                    viewModel = viewModel,
                    onNavigateToLoading = { navController.navigate(Screen.AnalysisLoading.route) },
                    onNavigateToResult = { id -> 
                        navController.navigate(Screen.AnalysisResult.createRoute(id)) {
                            popUpTo(Screen.Scanner.route) { saveState = true }
                        }
                    }
                )
            }

            composable(
                route = Screen.AnalysisLoading.route,
                enterTransition = { fadeIn(animationSpec = tween(300)) },
                exitTransition = { fadeOut(animationSpec = tween(300)) }
            ) {
                AnalysisLoadingScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.AnalysisResult.route,
                arguments = listOf(navArgument("analysisId") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("analysisId") ?: ""
                AnalysisResultScreen(
                    analysisId = id,
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToChat = { navController.navigate(Screen.Chat.route) }
                )
            }

            composable(Screen.Chat.route) {
                ChatScreen(
                    viewModel = viewModel,
                    onNavigateToPremium = { navController.navigate(Screen.Premium.route) }
                )
            }

            composable(Screen.Premium.route) {
                PremiumScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Profile.route) {
                ProfileScreen(
                    viewModel = viewModel,
                    onNavigateToPremium = { navController.navigate(Screen.Premium.route) }
                )
            }
        }
    }
}
