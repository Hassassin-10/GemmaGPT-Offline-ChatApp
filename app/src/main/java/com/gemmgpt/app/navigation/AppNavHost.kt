package com.gemmgpt.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gemmgpt.app.presentation.chat.ChatScreen
import com.gemmgpt.app.presentation.home.HomeScreen
import com.gemmgpt.app.presentation.knowledgebase.KnowledgeBaseScreen
import com.gemmgpt.app.presentation.modelmanager.ModelManagerScreen
import com.gemmgpt.app.presentation.settings.SettingsScreen
import com.gemmgpt.app.presentation.splash.SplashScreen

@Composable
fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Route.Splash.route
    ) {
        composable(Route.Splash.route) {
            SplashScreen(
                onNavigateToHome = {
                    navController.navigate(Route.Home.route) {
                        popUpTo(Route.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Route.Home.route) {
            HomeScreen(
                onOpenChat = { chatId ->
                    navController.navigate(Route.Chat.createRoute(chatId))
                },
                onNavigateToModelManager = {
                    navController.navigate(Route.ModelManager.route)
                },
                onNavigateToKnowledgeBase = {
                    navController.navigate(Route.KnowledgeBase.route)
                },
                onNavigateToSettings = {
                    navController.navigate(Route.Settings.route)
                }
            )
        }

        composable(
            route = Route.Chat.route,
            arguments = listOf(navArgument("chatId") { type = NavType.StringType })
        ) { backStackEntry ->
            val chatId = backStackEntry.arguments?.getString("chatId") ?: return@composable
            ChatScreen(
                chatId = chatId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Route.ModelManager.route) {
            ModelManagerScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Route.KnowledgeBase.route) {
            KnowledgeBaseScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Route.Settings.route) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
