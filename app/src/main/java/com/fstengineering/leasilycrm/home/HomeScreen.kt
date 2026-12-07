package com.fstengineering.leasilycrm.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.fstengineering.leasilycrm.Destinations
import com.fstengineering.leasilycrm.core.presentation.composables.SystemBarsTheme
import com.fstengineering.leasilycrm.core.presentation.models.UiEvent
import com.fstengineering.leasilycrm.core.presentation.utils.collectWithLifecycle
import com.fstengineering.leasilycrm.core.presentation.utils.strategies.DefaultErrorBottomSheetDataPropertiesStrategy
import com.fstengineering.leasilycrm.core.presentation.utils.uiMappers.toBottomSheetData
import com.fstengineering.leasilycrm.home.HomeViewModel.UiEvent.ShowError
import com.fstengineering.leasilycrm.home.presentation.composables.HomeBottomNavigationBar
import com.fstengineering.leasilycrm.home.presentation.composables.HomeTopAppBar
import com.fstengineering.leasilycrm.home.presentation.models.BottomNavBarDestination

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    isEstadiaRegistrationSuccess: Boolean,
    onEstadiaRegistrationSuccessHandle: () -> Unit,
    onSettingsSelect: () -> Unit,
    onProfileSelect: () -> Unit,
    dashboardPage: @Composable () -> Unit,
    leadsPage: @Composable (isSearching: Boolean, searchInput: String?) -> Unit,
    hospedesPage: @Composable (isSearching: Boolean, searchInput: String?) -> Unit,
    periodosOcupadosPage: @Composable () -> Unit,
    onUiEvent: (UiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current

    val navController = rememberNavController()

    val startedFromEstadiaCheckInCheckOutNotification =
        viewModel.startedFromEstadiaCheckInCheckOutNotification

    val corretorProfilePictureUrl by viewModel.corretorProfilePictureUrl.collectAsStateWithLifecycle()
    val todayCheckInsAndCheckOutsCount by viewModel.todayCheckInsAndCheckoutsCount.collectAsStateWithLifecycle()

    var currentBottomNavDestination: BottomNavBarDestination by rememberSaveable(
        startedFromEstadiaCheckInCheckOutNotification,
    ) {
        val startNavDestination =
            if (startedFromEstadiaCheckInCheckOutNotification) BottomNavBarDestination.Ocupacao
            else BottomNavBarDestination.Dashboard

        mutableStateOf(startNavDestination)
    }

    var isSearching by remember { mutableStateOf(false) }
    var searchInput by remember { mutableStateOf<String?>(null) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(Unit) {
        viewModel.init()
    }

    LaunchedEffect(viewModel, lifecycle) {
        viewModel.uiEvents.collectWithLifecycle(lifecycle) { uiEvent ->
            when (uiEvent) {
                is ShowError -> {
                    val errorData = uiEvent.error.toBottomSheetData(
                        DefaultErrorBottomSheetDataPropertiesStrategy
                    )
                    onUiEvent(UiEvent.ShowErrorBottomSheet(errorData))
                }
            }
        }
    }

    LaunchedEffect(isEstadiaRegistrationSuccess) {
        if (isEstadiaRegistrationSuccess) {
            currentBottomNavDestination = BottomNavBarDestination.Ocupacao

            navController.navigate(BottomNavBarDestination.Ocupacao.navDestination) {
                launchSingleTop = true
                restoreState = true
                popUpTo(navController.graph.startDestinationId) { saveState = true }
            }

            onEstadiaRegistrationSuccessHandle()
        }
    }

    SystemBarsTheme(
        statusBar = MaterialTheme.colorScheme.surface,
        navigationBar = MaterialTheme.colorScheme.surfaceContainer,
    )

    BackHandler(enabled = isSearching) {
        isSearching = false
        searchInput = null
    }

    Scaffold(
        topBar = {
            Column {
                HomeTopAppBar(
                    currentBottomNavDestination = currentBottomNavDestination,
                    corretorProfilePictureUrl = corretorProfilePictureUrl,
                    hasSearchButton = currentBottomNavDestination in listOf(
                        BottomNavBarDestination.Leads,
                        BottomNavBarDestination.Hospedes,
                    ),
                    onBack = {
                        isSearching = false
                        searchInput = null
                    },
                    isSearching = isSearching,
                    onSearchSelect = { isSearching = true },
                    searchInput = searchInput,
                    onSearchInputChange = { searchInput = it },
                    onProfileSelect = onProfileSelect,
                    onSettingsSelect = onSettingsSelect,
                )
                HorizontalDivider()
            }
        },
        bottomBar = {
            val enterBottomNavBarAnim =
                fadeIn() + slideInVertically(initialOffsetY = { fullHeight -> fullHeight })
            val exitBottomNavBarAnim =
                slideOutVertically(targetOffsetY = { fullHeight -> fullHeight }) + fadeOut()

            AnimatedVisibility(
                visible = !isSearching,
                enter = enterBottomNavBarAnim,
                exit = exitBottomNavBarAnim,
            ) {
                HomeBottomNavigationBar(
                    currentDestination = currentBottomNavDestination,
                    onDestinationSelect = { destination ->
                        currentBottomNavDestination = destination

                        navController.navigate(destination.navDestination) {
                            launchSingleTop = true
                            restoreState = true
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                        }
                    },
                    todayCheckInsAndCheckOutsCount = todayCheckInsAndCheckOutsCount,
                )
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing,
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { focusManager.clearFocus() }
            }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Destinations.Home(startedFromEstadiaCheckInCheckOutNotification),
            modifier = Modifier
                .padding(innerPadding)
        ) {
            navigation<Destinations.Home>(
                startDestination = if (startedFromEstadiaCheckInCheckOutNotification) {
                    Destinations.Home.PeriodosOcupados
                } else Destinations.Home.Dashboard,
            ) {
                composable<Destinations.Home.Dashboard> { dashboardPage() }

                composable<Destinations.Home.Leads> { leadsPage(isSearching, searchInput) }
                composable<Destinations.Home.Hospedes> { hospedesPage(isSearching, searchInput) }
                composable<Destinations.Home.PeriodosOcupados> { periodosOcupadosPage() }
            }
        }
    }
}
