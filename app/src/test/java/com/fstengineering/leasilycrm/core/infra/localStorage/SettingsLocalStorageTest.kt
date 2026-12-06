package com.fstengineering.leasilycrm.core.infra.localStorage

import com.fstengineering.leasilycrm.core.application.models.SettingsSharedReadModel
import com.fstengineering.leasilycrm.core.infra.localStorage.plain.PlainPreferences
import com.fstengineering.leasilycrm.testUtils.fakes.FakeLocalStorage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class SettingsLocalStorageTest {
    private val sut = SettingsLocalStorage(plainLocalStorage = FakeLocalStorage(PlainPreferences()))

    @Nested
    @DisplayName("setIsTodayCheckInCheckOutNotificationEnabled")
    inner class SetIsTodayCheckInCheckOutNotificationEnabledTests {
        @Test
        fun `Deve guardar a escolha quando o Corretor liga a notificação`() = runTest {
            sut.setIsTodayCheckInCheckOutNotificationEnabled(isEnabled = true)

            sut.watchSettings().first() shouldBeEqualTo
                SettingsSharedReadModel(isTodayCheckInCheckOutNotificationEnabled = true)
        }
    }

    @Nested
    @DisplayName("watchSettings")
    inner class WatchSettingsTests {
        @Test
        fun `Deve emitir a notificação desligada quando nada foi guardado`() = runTest {
            sut.watchSettings().first() shouldBeEqualTo
                SettingsSharedReadModel(isTodayCheckInCheckOutNotificationEnabled = false)
        }
    }
}
