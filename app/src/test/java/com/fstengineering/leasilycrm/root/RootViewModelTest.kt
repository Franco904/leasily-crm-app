package com.fstengineering.leasilycrm.root

import app.cash.turbine.test
import com.fstengineering.leasilycrm.core.infra.localStorage.CorretorLocalStorage
import com.fstengineering.leasilycrm.core.infra.localStorage.SettingsLocalStorage
import com.fstengineering.leasilycrm.root.RootViewModel.UiEvent.NavigateToFirstDestination
import com.fstengineering.leasilycrm.testUtils.annotations.ViewModelTest
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@ViewModelTest
class RootViewModelTest {
    private val corretorLocalStorageMock: CorretorLocalStorage = mockk(relaxUnitFun = true)
    private val settingsLocalStorageMock: SettingsLocalStorage = mockk(relaxUnitFun = true)

    @Nested
    @DisplayName("init")
    inner class InitTests {
        @Test
        fun `Deve abrir a tela inicial quando o app abre, dado que o login está desligado`() =
            runTest {
                val sut = createSut(isSignInEnabled = false)

                sut.uiEvents.test {
                    sut.init()

                    awaitItem() shouldBeEqualTo NavigateToFirstDestination(shouldSignIn = false)
                }
                coVerify(exactly = 0) { corretorLocalStorageMock.getIsSessionAlive() }
            }

        @Test
        fun `Deve abrir o login quando o app abre, dado que o login está ligado e não há sessão`() =
            runTest {
                coEvery { corretorLocalStorageMock.getIsSessionAlive() } returns false
                val sut = createSut(isSignInEnabled = true)

                sut.uiEvents.test {
                    sut.init()

                    awaitItem() shouldBeEqualTo NavigateToFirstDestination(shouldSignIn = true)
                }
            }

        @Test
        fun `Deve abrir a tela inicial quando o app abre, dado que o login está ligado e há sessão`() =
            runTest {
                coEvery { corretorLocalStorageMock.getIsSessionAlive() } returns true
                val sut = createSut(isSignInEnabled = true)

                sut.uiEvents.test {
                    sut.init()

                    awaitItem() shouldBeEqualTo NavigateToFirstDestination(shouldSignIn = false)
                }
            }
    }

    @Nested
    @DisplayName("uncheckAppNotificationSettings")
    inner class UncheckAppNotificationSettingsTests {
        @Test
        fun `Deve desligar a notificação de check-in e check-out quando o app abre, dado que a permissão de notificação foi negada`() =
            runTest {
                val sut = createSut(isSignInEnabled = false)

                sut.uncheckAppNotificationSettings()

                coVerify(exactly = 1) {
                    settingsLocalStorageMock.setIsTodayCheckInCheckOutNotificationEnabled(
                        isEnabled = false,
                    )
                }
            }
    }

    private fun createSut(isSignInEnabled: Boolean) = RootViewModel(
        isSignInEnabled = isSignInEnabled,
        corretorLocalStorage = corretorLocalStorageMock,
        settingsLocalStorage = settingsLocalStorageMock,
    )
}
