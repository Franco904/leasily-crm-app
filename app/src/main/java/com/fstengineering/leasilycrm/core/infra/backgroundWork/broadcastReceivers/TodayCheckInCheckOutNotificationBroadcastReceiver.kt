package com.fstengineering.leasilycrm.core.infra.backgroundWork.broadcastReceivers

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateTimeProvider
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.infra.dataSources.database.EstadiaSharedReadDataSource
import com.fstengineering.leasilycrm.core.infra.localStorage.CorretorLocalStorage
import com.fstengineering.leasilycrm.core.infra.localStorage.SettingsLocalStorage
import com.fstengineering.leasilycrm.core.infra.notifications.TodayCheckInCheckOutNotification
import com.fstengineering.leasilycrm.core.infra.utils.hasNotificationPermission
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class TodayCheckInCheckOutNotificationBroadcastReceiver : BroadcastReceiver(),
    KoinComponent {
    private val settingsLocalStorage: SettingsLocalStorage by inject()
    private val corretorLocalStorage: CorretorLocalStorage by inject()
    private val dateTimeProvider: AppDateTimeProvider by inject()
    private val estadiaSharedReadDataSource: EstadiaSharedReadDataSource by inject()

    private val applicationScope: CoroutineScope by inject()

    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_SHOW_TODAY_CHECK_IN_CHECK_OUT_NOTIFICATION) return

        applicationScope.launch {
            val isTodayCheckInCheckOutNotificationEnabled =
                settingsLocalStorage.watchSettings()
                    .firstOrNull()?.isTodayCheckInCheckOutNotificationEnabled
                    ?: false

            val isSessionAlive = corretorLocalStorage.getIsSessionAlive()

            if (
                dateTimeProvider.now().hour > 9 ||
                !isTodayCheckInCheckOutNotificationEnabled ||
                !isSessionAlive ||
                !context.hasNotificationPermission()
            ) {
                return@launch
            }

            val todayCheckInsCheckOutsToNotify =
                estadiaSharedReadDataSource.getCheckInsAndCheckOutsOfToday()
                    .fold(onError = { emptyList() }, onSuccess = { it })

            todayCheckInsCheckOutsToNotify.forEach {
                val notification = TodayCheckInCheckOutNotification.buildNotification(
                    context = context,
                    status = it,
                )

                // Permissão de notificação verificada acima via hasNotificationPermission(); o lint
                // não reconhece a checagem feita fora deste método
                NotificationManagerCompat.from(context)
                    .notify(TODAY_CHECK_IN_CHECK_OUT_NOTIFICATION_ID, notification)
            }
        }
    }

    companion object {
        const val ACTION_SHOW_TODAY_CHECK_IN_CHECK_OUT_NOTIFICATION =
            "show_today_check_in_check_out_notification"

        const val TODAY_CHECK_IN_CHECK_OUT_NOTIFICATION_ID = 1001
    }
}
