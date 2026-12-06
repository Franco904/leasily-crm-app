package com.fstengineering.leasilycrm.core.infra.localStorage

import com.fstengineering.leasilycrm.core.application.models.CorretorReadModel
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.api.requestDtos.corretor.UpdateCorretorDto
import com.fstengineering.leasilycrm.core.infra.api.responseDtos.corretor.SignInCorretorResponseDto
import com.fstengineering.leasilycrm.core.infra.localStorage.encrypted.EncryptedPreferences
import com.fstengineering.leasilycrm.testUtils.fakes.FakeLocalStorage
import io.ktor.http.Cookie
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class CorretorLocalStorageTest {
    private val sut = CorretorLocalStorage(
        encryptedLocalStorage = FakeLocalStorage(
            EncryptedPreferences(
                sessionCookie = Cookie(name = "session", value = "token"),
                name = "Ana",
                creciNumber = "12345",
                profilePictureUrl = "https://picture",
            ),
        ),
    )

    @Nested
    @DisplayName("getIsSessionAlive")
    inner class GetIsSessionAliveTests {
        @Test
        fun `Deve devolver verdadeiro quando há cookie de sessão guardado`() = runTest {
            sut.getIsSessionAlive() shouldBeEqualTo true
        }
    }

    @Nested
    @DisplayName("getUpdatePending")
    inner class GetUpdatePendingTests {
        @Test
        fun `Deve devolver o Creci a enviar quando a atualização está pendente`() = runTest {
            sut.saveUpdatePending()

            sut.getUpdatePending() shouldBeEqualTo
                AppResult.Success(UpdateCorretorDto(creciNumber = "12345"))
        }

        @Test
        fun `Deve devolver nulo quando a atualização está sincronizada`() = runTest {
            sut.saveUpdateSynced()

            sut.getUpdatePending() shouldBeEqualTo AppResult.Success(null)
        }
    }

    @Nested
    @DisplayName("watchProfile")
    inner class WatchProfileTests {
        @Test
        fun `Deve emitir o perfil do Corretor quando há nome e foto guardados`() = runTest {
            sut.watchProfile().first() shouldBeEqualTo AppResult.Success(
                CorretorReadModel(
                    name = "Ana",
                    creci = "12345",
                    profilePictureUrl = "https://picture",
                ),
            )
        }
    }

    @Nested
    @DisplayName("watchProfilePictureUrl")
    inner class WatchProfilePictureUrlTests {
        @Test
        fun `Deve emitir a foto do Corretor quando ela está guardada`() = runTest {
            sut.watchProfilePictureUrl().first() shouldBeEqualTo
                AppResult.Success("https://picture")
        }
    }

    @Nested
    @DisplayName("saveSignedIn")
    inner class SaveSignedInTests {
        @Test
        fun `Deve guardar o perfil e marcar a atualização como sincronizada quando o login é aceito`() =
            runTest {
                val response = SignInCorretorResponseDto(
                    id = 7,
                    name = "Bia",
                    creciNumber = "777",
                    profilePictureUrl = "https://other",
                )

                sut.saveUpdatePending()
                sut.saveSignedIn(response)

                sut.watchProfile().first() shouldBeEqualTo AppResult.Success(
                    CorretorReadModel(name = "Bia", creci = "777", profilePictureUrl = "https://other"),
                )
                sut.getUpdatePending() shouldBeEqualTo AppResult.Success(null)
            }
    }

    @Nested
    @DisplayName("saveCreci")
    inner class SaveCreciTests {
        @Test
        fun `Deve guardar o Creci quando o Corretor o edita`() = runTest {
            sut.saveCreci(creciNumber = "999")

            sut.watchProfile().first() shouldBeEqualTo AppResult.Success(
                CorretorReadModel(name = "Ana", creci = "999", profilePictureUrl = "https://picture"),
            )
        }
    }

    @Nested
    @DisplayName("saveUpdatePending")
    inner class SaveUpdatePendingTests {
        @Test
        fun `Deve marcar a atualização como pendente quando o envio falha`() = runTest {
            sut.saveUpdatePending()

            sut.getUpdatePending() shouldBeEqualTo
                AppResult.Success(UpdateCorretorDto(creciNumber = "12345"))
        }
    }

    @Nested
    @DisplayName("saveUpdateSynced")
    inner class SaveUpdateSyncedTests {
        @Test
        fun `Deve marcar a atualização como sincronizada quando o envio dá certo`() = runTest {
            sut.saveUpdatePending()
            sut.saveUpdateSynced()

            sut.getUpdatePending() shouldBeEqualTo AppResult.Success(null)
        }
    }

    @Nested
    @DisplayName("clearSession")
    inner class ClearSessionTests {
        @Test
        fun `Deve encerrar a sessão quando ela termina`() = runTest {
            sut.clearSession()

            sut.getIsSessionAlive() shouldBeEqualTo false
        }
    }
}
