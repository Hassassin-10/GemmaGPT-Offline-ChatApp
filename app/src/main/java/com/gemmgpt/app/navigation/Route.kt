package com.gemmgpt.app.navigation

sealed class Route(val route: String) {
    object Splash : Route("splash")
    object Home : Route("home")
    object Chat : Route("chat/{chatId}") {
        fun createRoute(chatId: String) = "chat/$chatId"
    }
    object ModelManager : Route("model_manager")
    object KnowledgeBase : Route("knowledge_base")
    object Settings : Route("settings")
}
