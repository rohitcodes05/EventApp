package com.example.eventapp.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.eventapp.ui.screens.SplashScreen
import com.example.eventapp.ui.screens.HomeScreen
import com.example.eventapp.ui.screens.SettingsScreen
import com.example.eventapp.ui.screens.auth.LoginScreen
import com.example.eventapp.ui.screens.auth.RegisterScreen
import com.example.eventapp.ui.screens.auth.ForgotPasswordScreen
import com.example.eventapp.ui.screens.admin.ManageUsersScreen
import com.example.eventapp.ui.screens.admin.ManageEventsScreen
import com.example.eventapp.ui.screens.admin.AddEditEventScreen
import com.example.eventapp.ui.viewmodel.AuthViewModel

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val MANAGE_USERS = "manage_users"
    const val MANAGE_EVENTS = "manage_events"
    const val ADD_EDIT_EVENT = "add_edit_event?eventId={eventId}"
    fun addEditEvent(eventId: String? = null) = "add_edit_event?eventId=${eventId ?: ""}"
}

@Composable
fun AppNavGraph(navController: NavHostController) {
    val authViewModel: AuthViewModel = hiltViewModel()
    val authState by authViewModel.authState.collectAsState()

    NavHost(navController = navController, startDestination = Routes.SPLASH) {

        composable(Routes.SPLASH) {
            SplashScreen(
                onNavigateToHome = { navController.navigate(Routes.HOME) { popUpTo(Routes.SPLASH) { inclusive = true } } },
                onNavigateToLogin = { navController.navigate(Routes.LOGIN) { popUpTo(Routes.SPLASH) { inclusive = true } } },
                authViewModel = authViewModel
            )
        }

        composable(Routes.LOGIN) {
            LoginScreen(
                onNavigateToRegister = { navController.navigate(Routes.REGISTER) },
                onNavigateToForgotPassword = { navController.navigate(Routes.FORGOT_PASSWORD) },
                onLoginSuccess = { navController.navigate(Routes.HOME) { popUpTo(Routes.LOGIN) { inclusive = true } } },
                authViewModel = authViewModel
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                onNavigateToLogin = { navController.popBackStack() },
                onRegisterSuccess = { navController.navigate(Routes.HOME) { popUpTo(Routes.LOGIN) { inclusive = true } } },
                authViewModel = authViewModel
            )
        }

        composable(Routes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                onBack = { navController.popBackStack() },
                authViewModel = authViewModel
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                onNavigateToSettings = { navController.navigate(Routes.SETTINGS) },
                onNavigateToManageUsers = { navController.navigate(Routes.MANAGE_USERS) },
                onNavigateToManageEvents = { navController.navigate(Routes.MANAGE_EVENTS) },
                onNavigateToAddEvent = { navController.navigate(Routes.addEditEvent()) },
                authViewModel = authViewModel,
                onNavigateToEditEvent = { eventId -> navController.navigate(Routes.addEditEvent(eventId)) }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } }
                },
                authViewModel = authViewModel
            )
        }

        composable(Routes.MANAGE_USERS) {
            ManageUsersScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.MANAGE_EVENTS) {
            ManageEventsScreen(
                onBack = { navController.popBackStack() },
                onAddEvent = { navController.navigate(Routes.addEditEvent()) },
                onEditEvent = { eventId -> navController.navigate(Routes.addEditEvent(eventId)) }
            )
        }

        composable(
            route = Routes.ADD_EDIT_EVENT,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType; defaultValue = "" })
        ) { backStackEntry ->
            val eventId = backStackEntry.arguments?.getString("eventId")?.takeIf { it.isNotBlank() }
            AddEditEventScreen(
                eventId = eventId,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
