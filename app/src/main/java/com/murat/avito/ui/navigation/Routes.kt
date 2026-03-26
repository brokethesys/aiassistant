package com.murat.avito.ui.navigation

object RootRoutes {
    const val Auth = "auth"
    const val Main = "main"
}

object MainRoutes {
    const val Chats = "chats"
    const val Profile = "profile"
    const val Chat = "chat"

    fun chatRoute(chatId: String): String = "$Chat/$chatId"
}
