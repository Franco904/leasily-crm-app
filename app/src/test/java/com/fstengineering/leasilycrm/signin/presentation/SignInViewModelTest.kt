package com.fstengineering.leasilycrm.signin.presentation

import app.cash.turbine.test
import com.fstengineering.leasilycrm.Destinations
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.infra.adapters.CredentialManagerAdapter
import com.fstengineering.leasilycrm.signin.application.useCases.SignInUseCase
import com.fstengineering.leasilycrm.testUtils.annotations.ViewModelTest
import com.fstengineering.leasilycrm.testUtils.faker
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@ViewModelTest
class SignInViewModelTest {
    private val signInMock: SignInUseCase = mockk(relaxUnitFun = true)
    private val credentialManagerMock: CredentialManagerAdapter = mockk(relaxUnitFun = true)

    private val idToken = faker.random.nextUUID()

    @Nested
    @DisplayName("onSignInSelect")
    inner class OnSignInSelectTests {
        @Test
        fun `Deve habilitar a seleção automática de conta quando a sessão não expirou`() =
            runTest {
                val sut = viewModelOf(hasSessionExpired = false)
                coEvery {
                    credentialManagerMock.chooseGoogleAccount(true)
                } returns AppResult.Success(idToken)
                coEvery { signInMock(idToken) } returns AppResult.Success(Unit)

                sut.uiEvents.test {
                    sut.onSignInSelect()

                    awaitItem() shouldBeEqualTo SignInViewModel.UiEvent.FinishSignIn
                }
                coVerify { credentialManagerMock.chooseGoogleAccount(true) }
            }

        @Test
        fun `Deve desabilitar a seleção automática de conta quando a sessão expirou`() =
            runTest {
                val sut = viewModelOf(hasSessionExpired = true)
                coEvery {
                    credentialManagerMock.chooseGoogleAccount(false)
                } returns AppResult.Error(ApplicationError.CorretorCancellation)

                sut.uiEvents.test {
                    sut.onSignInSelect()

                    awaitItem() shouldBeEqualTo SignInViewModel.UiEvent.CloseSignInAttempt
                }
                coVerify { credentialManagerMock.chooseGoogleAccount(false) }
            }

        @Test
        fun `Deve exibir o erro quando o login é recusado`() = runTest {
            val sut = viewModelOf(hasSessionExpired = false)
            coEvery {
                credentialManagerMock.chooseGoogleAccount(true)
            } returns AppResult.Success(idToken)
            coEvery { signInMock(idToken) } returns AppResult.Error(ApplicationError.NoInternet)

            sut.uiEvents.test {
                sut.onSignInSelect()

                awaitItem() shouldBeEqualTo
                    SignInViewModel.UiEvent.ShowError(ApplicationError.NoInternet)
            }
        }
    }

    private fun viewModelOf(hasSessionExpired: Boolean) = SignInViewModel(
        route = Destinations.SignIn(hasSessionExpired = hasSessionExpired),
        signIn = signInMock,
        credentialManager = credentialManagerMock,
    )
}
