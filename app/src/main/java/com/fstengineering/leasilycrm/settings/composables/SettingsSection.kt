package com.fstengineering.leasilycrm.settings.composables

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.infra.utils.hasNotificationPermission
import com.fstengineering.leasilycrm.settings.models.SettingsUiState
import android.provider.Settings as AndroidSettings

@Composable
fun SettingsSection(
    settings: SettingsUiState.Loaded,
    onIsTodayCheckInCheckOutNotificationEnabledChange: (Boolean) -> Unit,
    onNotificationPermissionDenied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = (LocalActivity.current ?: context) as Activity
    val lifecycleOwner = LocalLifecycleOwner.current

    val isAndroid13OrHigher = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    var hasOpenSettingsToAllowPermission = remember { false }

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isPermissionGranted ->
        if (!isPermissionGranted) {
            onNotificationPermissionDenied()

            return@rememberLauncherForActivityResult
        }

        onIsTodayCheckInCheckOutNotificationEnabledChange(true)
    }

    fun openAppNotificationSettings() {
        val intent = Intent().apply {
            action = AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS
            putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
        }

        context.startActivity(intent)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun requestNotificationPermission() {
        val isPreviousDeniedByCorretor =
            !activity.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)

        if (isPreviousDeniedByCorretor) {
            openAppNotificationSettings()
            hasOpenSettingsToAllowPermission = true

            return
        }

        requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    fun onSettingChange() {
        if (context.hasNotificationPermission()) {
            onIsTodayCheckInCheckOutNotificationEnabledChange(!settings.isTodayCheckInCheckOutNotificationEnabled)

            return
        }

        requestNotificationPermission()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                if (!context.hasNotificationPermission()) onIsTodayCheckInCheckOutNotificationEnabledChange(
                    false
                )

                val mustReloadNotificationSettings =
                    isAndroid13OrHigher && hasOpenSettingsToAllowPermission
                if (mustReloadNotificationSettings) onSettingChange()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(
        modifier = modifier
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.settings_notifications_group_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(16.dp))
        TodayCheckInCheckOutNotificationCard(
            isTodayCheckInCheckOutNotificationEnabled = settings.isTodayCheckInCheckOutNotificationEnabled,
            onIsTodayCheckInCheckOutNotificationEnabledChange = { onSettingChange() },
        )
        Spacer(modifier = Modifier.height(120.dp))
    }
}
