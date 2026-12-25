package com.fstengineering.leasilycrm.profile.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fstengineering.leasilycrm.core.presentation.composables.AppCircularProgressIndicator
import com.fstengineering.leasilycrm.core.presentation.composables.SystemBarsTheme
import com.fstengineering.leasilycrm.core.presentation.models.UiEvent
import com.fstengineering.leasilycrm.core.presentation.models.UiEvent.ShowErrorBottomSheet
import com.fstengineering.leasilycrm.core.presentation.models.UiEvent.ShowSnackBar
import com.fstengineering.leasilycrm.core.presentation.utils.collectWithLifecycle
import com.fstengineering.leasilycrm.core.presentation.utils.strategies.DefaultErrorBottomSheetDataPropertiesStrategy
import com.fstengineering.leasilycrm.core.presentation.utils.uiMappers.toBottomSheetData
import com.fstengineering.leasilycrm.profile.presentation.composables.ConfirmSignOutCorretorDialog
import com.fstengineering.leasilycrm.profile.presentation.composables.EditCorretorDialog
import com.fstengineering.leasilycrm.profile.presentation.composables.ProfileDataSection
import com.fstengineering.leasilycrm.profile.presentation.composables.ProfileScreenTopBar
import com.fstengineering.leasilycrm.profile.presentation.models.ProfileUiState
import com.fstengineering.leasilycrm.signin.presentation.utils.strategies.SignInErrorBottomSheetDataPropertiesStrategy

/** Com [isSignOutEnabled] falso (build sem login), a tela não oferece sair da conta. */
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    isSignOutEnabled: Boolean,
    onBack: () -> Unit,
    onUiEvent: (UiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val nameFieldError by viewModel.nameFieldError.collectAsStateWithLifecycle()
    val creciFieldError by viewModel.creciFieldError.collectAsStateWithLifecycle()

    var isSigningOut by remember { mutableStateOf(false) }
    var isConfirmingSigningOut by remember { mutableStateOf(false) }
    var isEditingCorretor by remember { mutableStateOf(false) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(Unit) {
        viewModel.init()
    }

    LaunchedEffect(viewModel, lifecycle) {
        viewModel.uiEvents.collectWithLifecycle(lifecycle) { uiEvent ->
            when (uiEvent) {
                is ProfileViewModel.UiEvent.ShowError -> {
                    isSigningOut = false

                    val errorData = uiEvent.error.toBottomSheetData(
                        DefaultErrorBottomSheetDataPropertiesStrategy,
                    )
                    onUiEvent(ShowErrorBottomSheet(errorData))
                }

                is ProfileViewModel.UiEvent.ShowSignOutError -> {
                    isSigningOut = false

                    val errorData = uiEvent.error.toBottomSheetData(
                        SignInErrorBottomSheetDataPropertiesStrategy,
                    )
                    onUiEvent(ShowErrorBottomSheet(errorData))
                }

                is ProfileViewModel.UiEvent.ShowEditSuccessSnackbar -> {
                    isEditingCorretor = false

                    onUiEvent(ShowSnackBar(uiEvent.messageId))
                }

                is ProfileViewModel.UiEvent.FinishSignOut -> {
                    isSigningOut = false
                }
            }
        }
    }

    SystemBarsTheme(
        statusBar = MaterialTheme.colorScheme.surface,
        navigationBar = MaterialTheme.colorScheme.surface,
    )

    Scaffold(
        topBar = {
            Column {
                ProfileScreenTopBar(
                    isSigningOut = isSigningOut,
                    onBack = onBack,
                )
                HorizontalDivider()
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = innerPadding.calculateStartPadding(LayoutDirection.Ltr) + 32.dp,
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(LayoutDirection.Ltr) + 32.dp,
                    bottom = innerPadding.calculateBottomPadding(),
                )
        ) {
            when (uiState) {
                is ProfileUiState.Loading -> {
                    AppCircularProgressIndicator(
                        modifier = Modifier
                            .size(64.dp)
                    )
                }

                is ProfileUiState.Loaded -> {
                    ProfileDataSection(
                        profileUiState = uiState as ProfileUiState.Loaded,
                        isSignOutEnabled = isSignOutEnabled,
                        isSigningOut = isSigningOut,
                        onSignOut = { isConfirmingSigningOut = true },
                        onEditCorretor = { if (!isEditingCorretor) isEditingCorretor = true }
                    )
                }
            }

            if (isEditingCorretor && uiState is ProfileUiState.Loaded) {
                val loadedState = (uiState as ProfileUiState.Loaded)

                EditCorretorDialog(
                    initialName = loadedState.name,
                    initialCreciNumber = loadedState.creciNumber,
                    nameError = nameFieldError,
                    creciNumberError = creciFieldError,
                    onNameChange = viewModel::onNameChange,
                    onCreciNumberChange = viewModel::onCreciNumberChange,
                    onCreciFocusLoss = viewModel::onCreciFocusLoss,
                    onEdit = { name, creciNumber ->
                        val editedCorretor =
                            loadedState.copy(name = name, creciNumber = creciNumber)

                        viewModel.editCorretor(editedCorretor)
                    },
                    onCancel = {
                        isEditingCorretor = false

                        viewModel.clearErrors()
                    },
                )
            }

            if (isConfirmingSigningOut) {
                ConfirmSignOutCorretorDialog(
                    onConfirmSignOut = {
                        isConfirmingSigningOut = false
                        isSigningOut = true

                        viewModel.signOut()
                    },
                    onCancel = { isConfirmingSigningOut = false },
                )
            }
        }
    }
}
