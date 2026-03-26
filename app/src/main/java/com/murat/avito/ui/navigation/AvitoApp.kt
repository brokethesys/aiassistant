package com.murat.avito.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.murat.avito.AvitoApplication
import com.murat.avito.ui.auth.AuthScreen
import com.murat.avito.ui.auth.AuthViewModel
import com.murat.avito.ui.theme.AvitoTheme
import com.murat.avito.util.SimpleViewModelFactory

@Composable
fun AvitoApp() {
    val context = LocalContext.current.applicationContext as AvitoApplication
    val container = context.container

    val darkTheme by container.settingsRepository.darkThemeEnabled.collectAsState(initial = false)
    val navController = rememberNavController()
    val startDestination = remember {
        if (container.firebaseAuth.currentUser != null) RootRoutes.Main else RootRoutes.Auth
    }

    AvitoTheme(darkTheme = darkTheme) {
        NavHost(
            navController = navController,
            startDestination = startDestination
        ) {
            composable(RootRoutes.Auth) {
                val authViewModel: AuthViewModel = viewModel(
                    factory = SimpleViewModelFactory {
                        AuthViewModel(
                            firebaseAuth = container.firebaseAuth,
                            networkMonitor = container.networkMonitor
                        )
                    }
                )
                AuthScreen(
                    viewModel = authViewModel,
                    onAuthSuccess = {
                        navController.navigate(RootRoutes.Main) {
                            popUpTo(RootRoutes.Auth) { inclusive = true }
                        }
                    }
                )
            }

            composable(RootRoutes.Main) {
                MainDrawerScreen(
                    onLoggedOut = {
                        navController.navigate(RootRoutes.Auth) {
                            popUpTo(RootRoutes.Main) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
