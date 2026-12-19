package com.fstengineering.leasilycrm.imovelDetails.presentation

import app.cash.turbine.test
import com.fstengineering.leasilycrm.Destinations
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.infra.dataSources.database.ImovelSharedWriteDataSource
import com.fstengineering.leasilycrm.imovelDetails.infra.dataSources.ImovelDetailsReadDataSource
import com.fstengineering.leasilycrm.imovelDetails.presentation.mappers.toUiState
import com.fstengineering.leasilycrm.imovelDetails.presentation.models.ImovelUiState
import com.fstengineering.leasilycrm.testUtils.annotations.ViewModelTest
import com.fstengineering.leasilycrm.testUtils.faker
import com.fstengineering.leasilycrm.testUtils.fakes.createFakeImovelReadModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@ViewModelTest
class ImovelDetailsViewModelTest {
    private val imovelDetailsReadDataSourceMock: ImovelDetailsReadDataSource =
        mockk(relaxUnitFun = true)
    private val imovelSharedWriteDataSourceMock: ImovelSharedWriteDataSource =
        mockk(relaxUnitFun = true)

    @Nested
    @DisplayName("init")
    inner class InitTests {
        @Test
        fun `Deve exibir os detalhes do Imóvel quando a tela é aberta`() = runTest {
            val imovel = createFakeImovelReadModel()
            every { imovelDetailsReadDataSourceMock.watchImovel(imovel.id) } returns
                flowOf(AppResult.Success(imovel))
            val sut = createSut(imovelId = imovel.id)

            sut.imovel.test {
                awaitItem() shouldBeEqualTo ImovelUiState.Loading

                sut.init()

                awaitItem() shouldBeEqualTo imovel.toUiState()
            }
        }

        @Test
        fun `Deve carregar o Imóvel uma única vez quando a tela é aberta mais de uma vez`() =
            runTest {
                val imovel = createFakeImovelReadModel()
                every { imovelDetailsReadDataSourceMock.watchImovel(imovel.id) } returns
                    flowOf(AppResult.Success(imovel))
                val sut = createSut(imovelId = imovel.id)

                sut.init()
                sut.init()

                verify(exactly = 1) { imovelDetailsReadDataSourceMock.watchImovel(imovel.id) }
            }

        @Test
        fun `Deve informar falha quando a tela é aberta, dado que o armazenamento local falha`() =
            runTest {
                val imovelId = faker.random.nextLong(bound = 9999)
                every { imovelDetailsReadDataSourceMock.watchImovel(imovelId) } returns
                    flowOf(AppResult.Error(ApplicationError.NoInternet))
                val sut = createSut(imovelId = imovelId)

                sut.uiEvents.test {
                    sut.init()

                    awaitItem() shouldBeEqualTo
                        ImovelDetailsViewModel.UiEvent.ShowErrorBottomSheet(ApplicationError.NoInternet)
                }
            }
    }

    @Nested
    @DisplayName("deleteImovel")
    inner class DeleteImovelTests {
        @Test
        fun `Deve confirmar exclusão quando o Imóvel exibido é excluído`() = runTest {
            val imovel = createFakeImovelReadModel()
            every { imovelDetailsReadDataSourceMock.watchImovel(imovel.id) } returns
                flowOf(AppResult.Success(imovel))
            coEvery { imovelSharedWriteDataSourceMock.delete(any()) } returns AppResult.Success(Unit)
            val sut = createSut(imovelId = imovel.id).also { it.init() }

            sut.uiEvents.test {
                sut.deleteImovel()

                awaitItem() shouldBeEqualTo ImovelDetailsViewModel.UiEvent.ShowDeleteSuccessSnackbar
            }
            coVerify { imovelSharedWriteDataSourceMock.delete(imovel.id) }
        }

        @Test
        fun `Deve exibir falha quando o Imóvel exibido é excluído, dado que o armazenamento local falha`() =
            runTest {
                val imovel = createFakeImovelReadModel()
                every { imovelDetailsReadDataSourceMock.watchImovel(imovel.id) } returns
                    flowOf(AppResult.Success(imovel))
                coEvery { imovelSharedWriteDataSourceMock.delete(any()) } returns
                    AppResult.Error(ApplicationError.NoInternet)
                val sut = createSut(imovelId = imovel.id).also { it.init() }

                sut.uiEvents.test {
                    sut.deleteImovel()

                    awaitItem() shouldBeEqualTo
                        ImovelDetailsViewModel.UiEvent.ShowErrorBottomSheet(ApplicationError.NoInternet)
                }
            }

        @Test
        fun `Deve ignorar exclusão quando solicitada, dado que o Imóvel ainda não foi carregado`() =
            runTest {
                val sut = createSut(imovelId = faker.random.nextLong(bound = 9999))

                sut.deleteImovel()

                coVerify(exactly = 0) { imovelSharedWriteDataSourceMock.delete(any()) }
            }
    }

    private fun createSut(imovelId: Long) = ImovelDetailsViewModel(
        route = Destinations.ImovelDetails(imovelId = imovelId),
        imovelDetailsReadDataSource = imovelDetailsReadDataSourceMock,
        imovelSharedWriteDataSource = imovelSharedWriteDataSourceMock,
    )
}
