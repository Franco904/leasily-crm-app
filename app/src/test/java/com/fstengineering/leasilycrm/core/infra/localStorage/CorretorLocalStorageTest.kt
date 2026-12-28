package com.fstengineering.leasilycrm.core.infra.localStorage

import com.fstengineering.leasilycrm.core.application.models.CorretorReadModel
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.api.responseDtos.corretor.SignInCorretorResponseDto
import com.fstengineering.leasilycrm.core.infra.localStorage.encrypted.EncryptedPreferences
import com.fstengineering.leasilycrm.testUtils.faker
import com.fstengineering.leasilycrm.testUtils.fakes.FakeLocalStorage
import io.ktor.http.Cookie
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class CorretorLocalStorageTest {
    private val name = faker.random.nextUUID()
    private val creciNumber = faker.random.nextInt(bound = 9999).toString()
    private val profilePictureUrl = faker.random.nextUUID()

    private val signedInPreferences = EncryptedPreferences(
        sessionCookie = Cookie(name = "session", value = faker.random.nextUUID()),
        name = name,
        creciNumber = creciNumber,
        profilePictureUrl = profilePictureUrl,
    )

    @Nested
    @DisplayName("getIsSessionAlive")
    inner class GetIsSessionAliveTests {
        @Test
        fun `Deve devolver verdadeiro quando há cookie de sessão guardado`() = runTest {
            createSut(signedInPreferences).getIsSessionAlive() shouldBeEqualTo true
        }
    }

    @Nested
    @DisplayName("watchProfile")
    inner class WatchProfileTests {
        @Test
        fun `Deve emitir o perfil do Corretor quando há nome e foto guardados`() = runTest {
            createSut(signedInPreferences).watchProfile().first() shouldBeEqualTo
                AppResult.Success(
                    CorretorReadModel(
                        name = name,
                        creci = creciNumber,
                        profilePictureUrl = profilePictureUrl,
                    ),
                )
        }

        @Test
        fun `Deve emitir o perfil vazio quando o perfil é aberto, dado que o Corretor ainda não informou nome nem Creci`() =
            runTest {
                createSut(EncryptedPreferences()).watchProfile().first() shouldBeEqualTo
                    AppResult.Success(
                        CorretorReadModel(name = null, creci = null, profilePictureUrl = null),
                    )
            }

        @Test
        fun `Deve emitir o perfil sem foto quando o perfil é aberto, dado que o Corretor informou nome e Creci sem login`() =
            runTest {
                val sut = createSut(EncryptedPreferences(name = name, creciNumber = creciNumber))

                sut.watchProfile().first() shouldBeEqualTo AppResult.Success(
                    CorretorReadModel(name = name, creci = creciNumber, profilePictureUrl = null),
                )
            }
    }

    @Nested
    @DisplayName("watchProfilePictureUrl")
    inner class WatchProfilePictureUrlTests {
        @Test
        fun `Deve emitir a foto do Corretor quando ela está guardada`() = runTest {
            createSut(signedInPreferences).watchProfilePictureUrl().first() shouldBeEqualTo
                AppResult.Success(profilePictureUrl)
        }
    }

    @Nested
    @DisplayName("saveSignedIn")
    inner class SaveSignedInTests {
        @Test
        fun `Deve guardar o perfil quando o login é aceito`() = runTest {
            val sut = createSut(EncryptedPreferences())
            val response = SignInCorretorResponseDto(
                id = faker.random.nextLong(),
                name = name,
                creciNumber = creciNumber,
                profilePictureUrl = profilePictureUrl,
            )

            sut.saveSignedIn(response)

            sut.watchProfile().first() shouldBeEqualTo AppResult.Success(
                CorretorReadModel(
                    name = name,
                    creci = creciNumber,
                    profilePictureUrl = profilePictureUrl,
                ),
            )
        }
    }

    @Nested
    @DisplayName("saveProfile")
    inner class SaveProfileTests {
        @Test
        fun `Deve guardar o nome e o Creci quando o Corretor edita o perfil`() = runTest {
            val sut = createSut(EncryptedPreferences())
            val editedName = faker.random.nextUUID()
            val editedCreciNumber = faker.random.nextInt(bound = 9999).toString()

            sut.saveProfile(name = editedName, creciNumber = editedCreciNumber)

            sut.watchProfile().first() shouldBeEqualTo AppResult.Success(
                CorretorReadModel(
                    name = editedName,
                    creci = editedCreciNumber,
                    profilePictureUrl = null,
                ),
            )
        }

        @Test
        fun `Deve apagar o nome e o Creci quando o Corretor os limpa no perfil`() = runTest {
            val sut = createSut(signedInPreferences)

            sut.saveProfile(name = null, creciNumber = null)

            sut.watchProfile().first() shouldBeEqualTo AppResult.Success(
                CorretorReadModel(name = null, creci = null, profilePictureUrl = profilePictureUrl),
            )
        }
    }

    @Nested
    @DisplayName("clearSession")
    inner class ClearSessionTests {
        @Test
        fun `Deve encerrar a sessão quando ela termina`() = runTest {
            val sut = createSut(signedInPreferences)

            sut.clearSession()

            sut.getIsSessionAlive() shouldBeEqualTo false
        }
    }

    private fun createSut(preferences: EncryptedPreferences) = CorretorLocalStorage(
        encryptedLocalStorage = FakeLocalStorage(preferences),
    )
}
