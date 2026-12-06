package com.fstengineering.leasilycrm.profile.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.domain.utils.ValidationErrors
import com.fstengineering.leasilycrm.core.infra.api.CorretorApi
import com.fstengineering.leasilycrm.core.infra.api.requestDtos.corretor.UpdateCorretorDto
import com.fstengineering.leasilycrm.core.infra.localStorage.CorretorLocalStorage
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class WriteCorretorUseCaseTest {
    private val corretorLocalStorageMock: CorretorLocalStorage = mockk(relaxUnitFun = true)
    private val corretorApiMock: CorretorApi = mockk(relaxUnitFun = true)

    private val sut = WriteCorretorUseCase(
        corretorLocalStorage = corretorLocalStorageMock,
        corretorApi = corretorApiMock,
    )

    private val creciNumber = "12345"

    @BeforeEach
    fun setUp() {
        coEvery { corretorLocalStorageMock.saveCreci(any()) } returns AppResult.Success(Unit)
        coEvery { corretorLocalStorageMock.saveUpdatePending() } returns AppResult.Success(Unit)
        coEvery { corretorLocalStorageMock.saveUpdateSynced() } returns AppResult.Success(Unit)
    }

    @Nested
    @DisplayName("invoke")
    inner class InvokeTests {
        @Test
        fun `Deve guardar o Creci e marcar a atualização como sincronizada quando o back-end aceita`() =
            runTest {
                coEvery {
                    corretorApiMock.update(UpdateCorretorDto(creciNumber = creciNumber))
                } returns AppResult.Success(Unit)

                val result = sut(creciNumber = creciNumber)

                result shouldBeEqualTo AppResult.Success(Unit)
                coVerify { corretorLocalStorageMock.saveCreci(creciNumber) }
                coVerify { corretorLocalStorageMock.saveUpdateSynced() }
            }

        @Test
        fun `Deve manter o Creci no dispositivo e marcar a atualização como pendente quando o back-end está inacessível`() =
            runTest {
                coEvery {
                    corretorApiMock.update(UpdateCorretorDto(creciNumber = creciNumber))
                } returns AppResult.Error(ApplicationError.NoInternet)

                val result = sut(creciNumber = creciNumber)

                result shouldBeEqualTo AppResult.Error(ApplicationError.NoInternet)
                coVerify { corretorLocalStorageMock.saveCreci(creciNumber) }
                coVerify { corretorLocalStorageMock.saveUpdatePending() }
            }

        @Test
        fun `Deve devolver o erro sem chamar o back-end quando guardar o Creci no dispositivo falha`() =
            runTest {
                coEvery {
                    corretorLocalStorageMock.saveCreci(creciNumber)
                } returns AppResult.Error(ApplicationError.NoInternet)

                val result = sut(creciNumber = creciNumber)

                result shouldBeEqualTo AppResult.Error(ApplicationError.NoInternet)
                coVerify(exactly = 0) { corretorApiMock.update(any()) }
            }

        @Test
        fun `Deve devolver o erro quando marcar a atualização como sincronizada falha`() =
            runTest {
                coEvery {
                    corretorApiMock.update(UpdateCorretorDto(creciNumber = creciNumber))
                } returns AppResult.Success(Unit)
                coEvery {
                    corretorLocalStorageMock.saveUpdateSynced()
                } returns AppResult.Error(ApplicationError.NoInternet)

                val result = sut(creciNumber = creciNumber)

                result shouldBeEqualTo AppResult.Error(ApplicationError.NoInternet)
            }

        @Test
        fun `Deve devolver o erro de validação sem guardar nada quando o Creci passa de 8 caracteres`() =
            runTest {
                val result = sut(creciNumber = "123456789")

                result shouldBeInstanceOf AppResult.Error::class
                (result as AppResult.Error).error shouldBeInstanceOf ValidationErrors::class

                coVerify(exactly = 0) { corretorLocalStorageMock.saveCreci(any()) }
                coVerify(exactly = 0) { corretorApiMock.update(any()) }
            }
    }
}
