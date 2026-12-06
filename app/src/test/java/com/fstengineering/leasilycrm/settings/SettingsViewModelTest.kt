package com.fstengineering.leasilycrm.settings

import com.fstengineering.leasilycrm.core.application.models.SettingsSharedReadModel
import com.fstengineering.leasilycrm.core.infra.localStorage.SettingsLocalStorage
import com.fstengineering.leasilycrm.settings.models.SettingsUiState
import com.fstengineering.leasilycrm.testUtils.annotations.ViewModelTest
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@ViewModelTest
class SettingsViewModelTest {
    private val settingsLocalStorageMock: SettingsLocalStorage = mockk(relaxUnitFun = true)

    private val sut = SettingsViewModel(settingsLocalStorage = settingsLocalStorageMock)

    private val settings = MutableStateFlow(
        SettingsSharedReadModel(isTodayCheckInCheckOutNotificationEnabled = true),
    )

    @BeforeEach
    fun setUp() {
        every { settingsLocalStorageMock.watchSettings() } returns settings
    }

    @Nested
    @DisplayName("init")
    inner class InitTests {
        @Test
        fun `Deve exibir as configurações guardadas quando a tela é aberta`() = runTest {
            sut.init()

            sut.settingsUiState.value shouldBeEqualTo SettingsUiState.Loaded(
                isTodayCheckInCheckOutNotificationEnabled = true,
            )
        }

        @Test
        fun `Deve observar as configurações uma só vez quando a tela é aberta de novo`() = runTest {
            sut.init()
            sut.init()

            verify(exactly = 1) { settingsLocalStorageMock.watchSettings() }
        }
    }

    @Nested
    @DisplayName("onIsTodayCheckInCheckOutNotificationEnabledChange")
    inner class OnIsTodayCheckInCheckOutNotificationEnabledChangeTests {
        @Test
        fun `Deve guardar a escolha quando o Corretor liga ou desliga a notificação`() = runTest {
            sut.onIsTodayCheckInCheckOutNotificationEnabledChange(isEnabled = false)

            coVerify {
                settingsLocalStorageMock.setIsTodayCheckInCheckOutNotificationEnabled(false)
            }
        }
    }
}
