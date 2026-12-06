package com.fstengineering.leasilycrm.signin.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.infra.api.CorretorApi
import com.fstengineering.leasilycrm.core.infra.api.requestDtos.corretor.SignInRequestDto
import com.fstengineering.leasilycrm.core.infra.api.responseDtos.corretor.SignInCorretorResponseDto
import com.fstengineering.leasilycrm.core.infra.localStorage.CorretorLocalStorage
import com.fstengineering.leasilycrm.testUtils.faker
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class SignInUseCaseTest {
    private val corretorApiMock: CorretorApi = mockk(relaxUnitFun = true)
    private val corretorLocalStorageMock: CorretorLocalStorage = mockk(relaxUnitFun = true)

    private val sut = SignInUseCase(
        corretorApi = corretorApiMock,
        corretorLocalStorage = corretorLocalStorageMock,
    )

    private val idToken = faker.random.nextUUID()

    private val signInResponseDto = SignInCorretorResponseDto(
        id = faker.random.nextLong(bound = 9999) + 1,
        name = faker.random.nextUUID(),
        creciNumber = null,
        profilePictureUrl = faker.random.nextUUID(),
    )

    @Nested
    @DisplayName("invoke")
    inner class InvokeTests {
        @Test
        fun `Deve guardar o Corretor no dispositivo quando o back-end aceita o login`() = runTest {
            coEvery {
                corretorApiMock.signIn(SignInRequestDto(idToken = idToken))
            } returns AppResult.Success(signInResponseDto)
            coEvery {
                corretorLocalStorageMock.saveSignedIn(signInResponseDto)
            } returns AppResult.Success(Unit)

            val result = sut(idToken = idToken)

            result shouldBeEqualTo AppResult.Success(Unit)
            coVerify { corretorLocalStorageMock.saveSignedIn(signInResponseDto) }
        }

        @Test
        fun `Deve encerrar a sessão e devolver o erro quando o login foi aceito mas guardar no dispositivo falha`() =
            runTest {
                coEvery { corretorLocalStorageMock.clearSession() } returns AppResult.Success(Unit)
                coEvery {
                    corretorApiMock.signIn(SignInRequestDto(idToken = idToken))
                } returns AppResult.Success(signInResponseDto)
                coEvery {
                    corretorLocalStorageMock.saveSignedIn(signInResponseDto)
                } returns AppResult.Error(ApplicationError.NoInternet)

                val result = sut(idToken = idToken)

                result shouldBeEqualTo AppResult.Error(ApplicationError.NoInternet)
                coVerify { corretorLocalStorageMock.clearSession() }
            }

        @Test
        fun `Deve devolver o erro sem guardar nada quando o back-end recusa o login`() = runTest {
            coEvery {
                corretorApiMock.signIn(SignInRequestDto(idToken = idToken))
            } returns AppResult.Error(ApplicationError.NoInternet)

            val result = sut(idToken = idToken)

            result shouldBeEqualTo AppResult.Error(ApplicationError.NoInternet)
            coVerify(exactly = 0) { corretorLocalStorageMock.saveSignedIn(any()) }
        }
    }
}
