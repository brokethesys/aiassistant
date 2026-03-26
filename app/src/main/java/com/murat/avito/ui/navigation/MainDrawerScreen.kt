package com.murat.avito.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.murat.avito.AvitoApplication
import com.murat.avito.ui.chat.ChatScreen
import com.murat.avito.ui.chat.ChatViewModel
import com.murat.avito.ui.chats.ChatsScreen
import com.murat.avito.ui.chats.ChatsViewModel
import com.murat.avito.ui.profile.ProfileScreen
import com.murat.avito.ui.profile.ProfileViewModel
import com.murat.avito.util.SimpleViewModelFactory
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDrawerScreen(
    onLoggedOut: () -> Unit
) {
    val context = LocalContext.current.applicationContext as AvitoApplication
    val container = context.container

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()

    val chatsViewModel: ChatsViewModel = viewModel(
        factory = SimpleViewModelFactory {
            ChatsViewModel(container.chatRepository)
        }
    )

    val profileViewModel: ProfileViewModel = viewModel(
        factory = SimpleViewModelFactory {
            ProfileViewModel(
                firebaseAuth = container.firebaseAuth,
                firebaseStorage = container.firebaseStorage,
                settingsRepository = container.settingsRepository
            )
        }
    )

    val backstack by navController.currentBackStackEntryAsState()
    val route = backstack?.destination?.route.orEmpty()

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !route.startsWith(MainRoutes.Chat),
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Навигация")

                    val state by chatsViewModel.uiState.collectAsState()
                    OutlinedTextField(
                        value = state.queryDraft,
                        onValueChange = chatsViewModel::updateQueryDraft,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Поиск по чатам") },
                        trailingIcon = {
                            IconButton(onClick = {
                                chatsViewModel.submitSearch()
                                navController.navigate(MainRoutes.Chats) {
                                    launchSingleTop = true
                                }
                                scope.launch { drawerState.close() }
                            }) {
                                Icon(Icons.Default.Search, contentDescription = "Искать")
                            }
                        },
                        singleLine = true
                    )

                    NavigationDrawerItem(
                        label = { Text("Новый чат") },
                        selected = false,
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        onClick = {
                            chatsViewModel.createChat { chatId ->
                                navController.navigate(MainRoutes.chatRoute(chatId))
                            }
                            scope.launch { drawerState.close() }
                        }
                    )

                    NavigationDrawerItem(
                        label = { Text("Главная / Список чатов") },
                        selected = route == MainRoutes.Chats,
                        icon = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null) },
                        onClick = {
                            navController.navigate(MainRoutes.Chats) {
                                launchSingleTop = true
                            }
                            scope.launch { drawerState.close() }
                        }
                    )

                    NavigationDrawerItem(
                        label = { Text("Профиль") },
                        selected = route == MainRoutes.Profile,
                        icon = { Icon(Icons.Default.AccountCircle, contentDescription = null) },
                        onClick = {
                            navController.navigate(MainRoutes.Profile) {
                                launchSingleTop = true
                            }
                            scope.launch { drawerState.close() }
                        }
                    )
                }
            }
        }
    ) {
        NavHost(
            navController = navController,
            startDestination = MainRoutes.Chats
        ) {
            composable(MainRoutes.Chats) {
                ChatsScreen(
                    viewModel = chatsViewModel,
                    onOpenChat = { chatId ->
                        navController.navigate(MainRoutes.chatRoute(chatId))
                    },
                    onOpenDrawer = {
                        scope.launch { drawerState.open() }
                    }
                )
            }

            composable(MainRoutes.Profile) {
                ProfileScreen(
                    viewModel = profileViewModel,
                    onLoggedOut = onLoggedOut,
                    onOpenDrawer = {
                        scope.launch { drawerState.open() }
                    }
                )
            }

            composable(
                route = "${MainRoutes.Chat}/{chatId}",
                arguments = listOf(navArgument("chatId") { type = NavType.StringType })
            ) { backStackEntry ->
                val chatId = backStackEntry.arguments?.getString("chatId") ?: return@composable
                val chatViewModel: ChatViewModel = viewModel(
                    key = "chat:$chatId",
                    factory = SimpleViewModelFactory {
                        ChatViewModel(
                            chatId = chatId,
                            chatRepository = container.chatRepository,
                            gigaChatRepository = container.gigaChatRepository,
                            settingsRepository = container.settingsRepository,
                            networkMonitor = container.networkMonitor
                        )
                    }
                )
                ChatScreen(
                    viewModel = chatViewModel,
                    onBack = { navController.navigateUp() }
                )
            }
        }
    }
}
