package com.example.securediary.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.securediary.data.security.BiometricAuthHelper
import com.example.securediary.ui.calendar.CalendarScreen
import com.example.securediary.ui.calendar.CalendarViewModel
import com.example.securediary.ui.entry.EntryScreen
import com.example.securediary.ui.entry.EntryViewModel
import com.example.securediary.ui.search.SearchScreen
import com.example.securediary.ui.search.SearchViewModel
import com.example.securediary.ui.security.LockScreen
import com.example.securediary.ui.security.SecurityViewModel
import com.example.securediary.ui.security.SetupPinScreen
import com.example.securediary.ui.settings.SettingsScreen
import com.example.securediary.ui.settings.SettingsViewModel
import java.time.LocalDate

@Composable
fun NavGraph(
    securityViewModel: SecurityViewModel,
    biometricAuthHelper: BiometricAuthHelper,
    modifier: Modifier = Modifier
) {
    val securityState by securityViewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    AnimatedContent(
        targetState = Pair(securityState.isPinSet, securityState.isUnlocked),
        transitionSpec = { fadeIn().togetherWith(fadeOut()) },
        label = "auth_state_transition"
    ) { (isPinSet, isUnlocked) ->
        when {
            !isPinSet -> {
                SetupPinScreen(
                    viewModel = securityViewModel,
                    modifier = modifier.fillMaxSize()
                )
            }
            !isUnlocked -> {
                LockScreen(
                    viewModel = securityViewModel,
                    biometricAuthHelper = biometricAuthHelper,
                    modifier = modifier.fillMaxSize()
                )
            }
            else -> {
                NavHost(
                    navController = navController,
                    startDestination = Routes.CALENDAR,
                    modifier = modifier.fillMaxSize()
                ) {
                    composable(Routes.CALENDAR) {
                        val calendarViewModel: CalendarViewModel = hiltViewModel()
                        CalendarScreen(
                            viewModel = calendarViewModel,
                            onNavigateToEntry = { date ->
                                navController.navigate(Routes.entryRoute(date))
                            },
                            onNavigateToSearch = {
                                navController.navigate(Routes.SEARCH)
                            },
                            onNavigateToSettings = {
                                navController.navigate(Routes.SETTINGS)
                            }
                        )
                    }

                    composable(
                        route = Routes.ENTRY,
                        arguments = listOf(
                            navArgument("date") { type = NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val dateString = backStackEntry.arguments?.getString("date")
                        val date = dateString?.let { LocalDate.parse(it) } ?: LocalDate.now()
                        val entryViewModel: EntryViewModel = hiltViewModel()

                        EntryScreen(
                            date = date,
                            viewModel = entryViewModel,
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(Routes.SEARCH) {
                        val searchViewModel: SearchViewModel = hiltViewModel()
                        SearchScreen(
                            viewModel = searchViewModel,
                            onNavigateToEntry = { date ->
                                navController.navigate(Routes.entryRoute(date))
                            },
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        val settingsViewModel: SettingsViewModel = hiltViewModel()
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    }
}
