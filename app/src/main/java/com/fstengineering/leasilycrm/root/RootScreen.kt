package com.fstengineering.leasilycrm.root

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fstengineering.leasilycrm.BuildConfig
import com.fstengineering.leasilycrm.Destinations
import com.fstengineering.leasilycrm.core.infra.utils.hasNotificationPermission
import com.fstengineering.leasilycrm.core.presentation.composables.AppCircularProgressIndicator
import com.fstengineering.leasilycrm.core.presentation.composables.SystemBarsTheme
import com.fstengineering.leasilycrm.core.presentation.utils.collectWithLifecycle
import com.fstengineering.leasilycrm.root.RootViewModel.UiEvent.NavigateToFirstDestination

@Composable
fun RootScreen(
    viewModel: RootViewModel,
    startedFromEstadiaNotificationPopUp: Boolean,
    onNavigateToFirstDestination: (Any) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(Unit) {
        viewModel.init()

        if (!context.hasNotificationPermission()) {
            viewModel.uncheckAppNotificationSettings()
        }
    }

    LaunchedEffect(viewModel, lifecycle) {
        viewModel.uiEvents.collectWithLifecycle(lifecycle) { uiEvent ->
            when (uiEvent) {
                is NavigateToFirstDestination -> {
                    val firstDestination = when {
                        uiEvent.isSessionAlive || BuildConfig.SKIP_AUTH -> {
                            Destinations.Home(startedFromEstadiaNotificationPopUp)
                        }

                        else -> Destinations.SignIn(hasSessionExpired = false)
                    }

                    onNavigateToFirstDestination(firstDestination)
                }
            }
        }
    }

    SystemBarsTheme(
        statusBar = MaterialTheme.colorScheme.surface,
        navigationBar = MaterialTheme.colorScheme.surface,
    )

    Scaffold(
        modifier = modifier
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AppCircularProgressIndicator(
                modifier = Modifier
                    .size(64.dp)
            )
        }
    }
}
