package com.fstengineering.leasilycrm.profile.presentation

import app.cash.turbine.test
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.application.models.CorretorReadModel
import com.fstengineering.leasilycrm.core.application.services.CorretorSessionService
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.infra.adapters.CredentialManagerAdapter
import com.fstengineering.leasilycrm.core.infra.localStorage.CorretorLocalStorage
import com.fstengineering.leasilycrm.profile.presentation.models.ProfileUiState
import com.fstengineering.leasilycrm.testUtils.annotations.ViewModelTest
import com.fstengineering.leasilycrm.testUtils.faker
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@ViewModelTest
class ProfileViewModelTest {
    private val corretorLocalStorageMock: CorretorLocalStorage = mockk(relaxUnitFun = true)
    private val credentialManagerMock: CredentialManagerAdapter = mockk(relaxUnitFun = true)
    private val corretorSessionServiceMock: CorretorSessionService = mockk(relaxUnitFun = true)

    private val sut = ProfileViewModel(
        credentialManager = credentialManagerMock,
        corretorSessionService = corretorSessionServiceMock,
        corretorLocalStorage = corretorLocalStorageMock,
    )

    private val corretor = CorretorReadModel(
        name = faker.random.nextUUID(),
        creci = faker.random.nextInt(bound = 9999).toString(),
        profilePictureUrl = null,
    )

    @BeforeEach
    fun setUp() {
        every { corretorLocalStorageMock.watchProfile() } returns
            flowOf(AppResult.Success(corretor))
        coEvery { corretorLocalStorageMock.saveProfile(any(), any()) } returns
            AppResult.Success(Unit)
    }

    @Nested
    @DisplayName("init")
    inner class InitTests {
        @Test
        fun `Deve exibir o perfil guardado no aparelho quando a tela é aberta`() = runTest {
            sut.init()

            sut.uiState.value shouldBeEqualTo ProfileUiState.Loaded(
                name = corretor.name,
                creciNumber = corretor.creci,
                profilePictureUrl = null,
            )
        }

        @Test
        fun `Deve avisar a falha quando a tela é aberta, dado que o aparelho não consegue ler o perfil`() =
            runTest {
                every { corretorLocalStorageMock.watchProfile() } returns
                    flowOf(AppResult.Error(ApplicationError.Unknown))

                sut.uiEvents.test {
                    sut.init()

                    awaitItem() shouldBeEqualTo
                        ProfileViewModel.UiEvent.ShowError(ApplicationError.Unknown)
                }
            }
    }

    @Nested
    @DisplayName("editCorretor")
    inner class EditCorretorTests {
        @Test
        fun `Deve guardar o nome e o Creci no aparelho quando o Corretor edita o perfil`() =
            runTest {
                val editedName = faker.random.nextUUID()
                val editedCreciNumber = faker.random.nextInt(bound = 9999).toString()
                sut.init()

                sut.uiEvents.test {
                    sut.editCorretor(
                        loadedUiState().copy(name = editedName, creciNumber = editedCreciNumber)
                    )

                    awaitItem() shouldBeEqualTo ProfileViewModel.UiEvent.ShowEditSuccessSnackbar(
                        messageId = R.string.edit_corretor_success_message,
                    )
                }
                coVerify(exactly = 1) {
                    corretorLocalStorageMock.saveProfile(
                        name = editedName,
                        creciNumber = editedCreciNumber,
                    )
                }
            }

        @Test
        fun `Deve avisar a falha quando o Corretor edita o perfil, dado que o aparelho não consegue guardá-lo`() =
            runTest {
                coEvery { corretorLocalStorageMock.saveProfile(any(), any()) } returns
                    AppResult.Error(ApplicationError.Unknown)
                sut.init()

                sut.uiEvents.test {
                    sut.editCorretor(loadedUiState().copy(name = faker.random.nextUUID()))

                    awaitItem() shouldBeEqualTo
                        ProfileViewModel.UiEvent.ShowError(ApplicationError.Unknown)
                }
            }

        @Test
        fun `Deve avisar que nada mudou quando o Corretor edita o perfil, dado que não alterou nenhum dado`() =
            runTest {
                sut.init()

                sut.uiEvents.test {
                    sut.editCorretor(loadedUiState())

                    awaitItem() shouldBeEqualTo ProfileViewModel.UiEvent.ShowEditSuccessSnackbar(
                        messageId = R.string.no_data_changed_success_message,
                    )
                }
                coVerify(exactly = 0) { corretorLocalStorageMock.saveProfile(any(), any()) }
            }
    }

    @Nested
    @DisplayName("signOut")
    inner class SignOutTests {
        @Test
        fun `Deve encerrar a sessão quando o Corretor sai da conta`() = runTest {
            coEvery { credentialManagerMock.clearGoogleCredentialState() } returns
                AppResult.Success(Unit)

            sut.uiEvents.test {
                sut.signOut()

                awaitItem() shouldBeEqualTo ProfileViewModel.UiEvent.FinishSignOut
            }
            coVerify(exactly = 1) { corretorSessionServiceMock.onCorretorInitiatedSignOut() }
        }

        @Test
        fun `Deve manter a sessão e avisar a falha quando o Corretor sai da conta, dado que a conta Google não é desconectada`() =
            runTest {
                coEvery { credentialManagerMock.clearGoogleCredentialState() } returns
                    AppResult.Error(ApplicationError.Unknown)

                sut.uiEvents.test {
                    sut.signOut()

                    awaitItem() shouldBeEqualTo
                        ProfileViewModel.UiEvent.ShowSignOutError(ApplicationError.Unknown)
                }
                coVerify(exactly = 0) { corretorSessionServiceMock.onCorretorInitiatedSignOut() }
            }
    }

    private fun loadedUiState(): ProfileUiState.Loaded =
        sut.uiState.value.shouldBeInstanceOf<ProfileUiState.Loaded>()
}
