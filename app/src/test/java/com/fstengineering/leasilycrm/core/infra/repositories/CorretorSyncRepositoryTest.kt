package com.fstengineering.leasilycrm.core.infra.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.infra.api.CorretorApi
import com.fstengineering.leasilycrm.core.infra.api.requestDtos.corretor.UpdateCorretorDto
import com.fstengineering.leasilycrm.core.infra.localStorage.CorretorLocalStorage
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class CorretorSyncRepositoryTest {
    private val corretorApiMock: CorretorApi = mockk(relaxUnitFun = true)
    private val corretorLocalStorageMock: CorretorLocalStorage = mockk(relaxUnitFun = true)

    private val sut = CorretorSyncRepository(
        corretorApi = corretorApiMock,
        corretorLocalStorage = corretorLocalStorageMock,
    )

    private val updateCorretorDto = UpdateCorretorDto(creciNumber = "12345")

    @Nested
    @DisplayName("retryUpdate")
    inner class RetryUpdateTests {
        @Test
        fun `Deve enviar o Creci e marcar como sincronizada quando há atualização pendente`() =
            runTest {
                coEvery {
                    corretorLocalStorageMock.getUpdatePending()
                } returns AppResult.Success(updateCorretorDto)
                coEvery { corretorApiMock.update(updateCorretorDto) } returns AppResult.Success(Unit)
                coEvery { corretorLocalStorageMock.saveUpdateSynced() } returns AppResult.Success(Unit)

                val result = sut.retryUpdate()

                result shouldBeEqualTo AppResult.Success(Unit)
                coVerify { corretorLocalStorageMock.saveUpdateSynced() }
            }

        @Test
        fun `Deve devolver sucesso sem chamar o back-end quando não há atualização pendente`() =
            runTest {
                coEvery { corretorLocalStorageMock.getUpdatePending() } returns AppResult.Success(null)

                val result = sut.retryUpdate()

                result shouldBeEqualTo AppResult.Success(Unit)
                coVerify(exactly = 0) { corretorApiMock.update(any()) }
            }

        @Test
        fun `Deve manter a atualização pendente e devolver o erro quando o back-end está inacessível`() =
            runTest {
                coEvery {
                    corretorLocalStorageMock.getUpdatePending()
                } returns AppResult.Success(updateCorretorDto)
                coEvery {
                    corretorApiMock.update(updateCorretorDto)
                } returns AppResult.Error(ApplicationError.NoInternet)

                val result = sut.retryUpdate()

                result shouldBeEqualTo AppResult.Error(ApplicationError.NoInternet)
                coVerify(exactly = 0) { corretorLocalStorageMock.saveUpdateSynced() }
            }
    }
}
