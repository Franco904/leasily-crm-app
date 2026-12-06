package com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation

import app.cash.turbine.test
import com.fstengineering.leasilycrm.Destinations
import com.fstengineering.leasilycrm.core.application.useCases.RegisterEstadiaCheckOutUseCase
import com.fstengineering.leasilycrm.core.application.useCases.UndoRegisterEstadiaCheckOutUseCase
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.core.infra.dataSources.database.EstadiaSharedWriteDataSource
import com.fstengineering.leasilycrm.core.infra.localStorage.interfaces.LocalStorage
import com.fstengineering.leasilycrm.core.infra.localStorage.plain.PlainPreferences
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.ClienteReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.dataSources.PeriodoOcupadoDetailsReadDataSource
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.models.PeriodoOcupadoDetailsUiState
import com.fstengineering.leasilycrm.testUtils.annotations.ViewModelTest
import com.fstengineering.leasilycrm.testUtils.faker
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.amshove.kluent.shouldBeNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

@ViewModelTest
class PeriodoOcupadoDetailsViewModelTest {
    private val periodoOcupadoDetailsReadDataSourceMock: PeriodoOcupadoDetailsReadDataSource =
        mockk(relaxUnitFun = true)
    private val registerEstadiaCheckOutMock: RegisterEstadiaCheckOutUseCase =
        mockk(relaxUnitFun = true)
    private val undoRegisterEstadiaCheckOutMock: UndoRegisterEstadiaCheckOutUseCase =
        mockk(relaxUnitFun = true)
    private val estadiaSharedWriteDataSourceMock: EstadiaSharedWriteDataSource =
        mockk(relaxUnitFun = true)
    private val plainLocalStorageMock: LocalStorage<PlainPreferences> = mockk(relaxUnitFun = true)

    private lateinit var sut: PeriodoOcupadoDetailsViewModel

    private val periodoOcupadoId = faker.random.nextLong(bound = 9999)
    private val clienteId = faker.random.nextLong(bound = 9999)

    @BeforeEach
    fun setUp() {
        coEvery { plainLocalStorageMock.readPreferences() } returns
            AppResult.Success(flowOf(PlainPreferences()))

        sut = PeriodoOcupadoDetailsViewModel(
            route = Destinations.PeriodoOcupadoDetails(
                periodoOcupadoId = periodoOcupadoId,
                cameFromImovel = true,
                cameFromCliente = false,
            ),
            periodoOcupadoDetailsReadDataSource = periodoOcupadoDetailsReadDataSourceMock,
            registerEstadiaCheckOut = registerEstadiaCheckOutMock,
            undoRegisterEstadiaCheckOut = undoRegisterEstadiaCheckOutMock,
            estadiaSharedWriteDataSource = estadiaSharedWriteDataSourceMock,
            plainLocalStorage = plainLocalStorageMock,
        )
    }

    @Nested
    @DisplayName("init")
    inner class InitTests {
        @Test
        fun `Deve exibir a Estadia quando a tela de detalhes é aberta`() = runTest {
            val estadia = createPeriodoOcupadoReadModel(clienteId = clienteId)
            every { periodoOcupadoDetailsReadDataSourceMock.watchPeriodoOcupado(periodoOcupadoId) } returns
                flowOf(AppResult.Success(estadia))

            sut.init()

            val loaded = sut.uiState.value.shouldBeInstanceOf<PeriodoOcupadoDetailsUiState.Loaded>()

            loaded.id shouldBeEqualTo periodoOcupadoId
            loaded.clienteId shouldBeEqualTo clienteId
            loaded.isPeriodoIndisponivel shouldBeEqualTo false
        }

        @Test
        fun `Deve exibir o Período indisponível quando a tela de detalhes é aberta, dado que o Período Ocupado não tem Cliente`() =
            runTest {
                loadSut(createPeriodoOcupadoReadModel(clienteId = null))

                val loaded =
                    sut.uiState.value.shouldBeInstanceOf<PeriodoOcupadoDetailsUiState.Loaded>()

                loaded.isPeriodoIndisponivel shouldBeEqualTo true
            }

        @Test
        fun `Deve indicar a navegação vinda do Imóvel quando a tela de detalhes é aberta a partir do Imóvel`() =
            runTest {
                loadSut(createPeriodoOcupadoReadModel(clienteId = clienteId))

                val loaded =
                    sut.uiState.value.shouldBeInstanceOf<PeriodoOcupadoDetailsUiState.Loaded>()

                loaded.cameFromImovel shouldBeEqualTo true
                loaded.cameFromCliente shouldBeEqualTo false
            }

        @Test
        fun `Deve tratar como não informados os textos opcionais em branco quando a tela de detalhes é aberta`() =
            runTest {
                loadSut(
                    createPeriodoOcupadoReadModel(clienteId = clienteId).copy(
                        observations = "  ",
                        vehicleMake = "",
                        vehicleColor = " ",
                        vehicleLicensePlate = "",
                    ),
                )

                val loaded =
                    sut.uiState.value.shouldBeInstanceOf<PeriodoOcupadoDetailsUiState.Loaded>()

                loaded.observations.shouldBeNull()

                loaded.vehicleMake.shouldBeNull()
                loaded.vehicleColor.shouldBeNull()
                loaded.vehicleLicensePlate.shouldBeNull()
            }

        @Test
        fun `Deve manter os textos opcionais informados quando a tela de detalhes é aberta`() =
            runTest {
                loadSut(
                    createPeriodoOcupadoReadModel(clienteId = clienteId).copy(
                        observations = "Chega de madrugada",
                        vehicleMake = "Fiat",
                    ),
                )

                val loaded =
                    sut.uiState.value.shouldBeInstanceOf<PeriodoOcupadoDetailsUiState.Loaded>()

                loaded.observations shouldBeEqualTo "Chega de madrugada"
                loaded.vehicleMake shouldBeEqualTo "Fiat"
            }

        @Test
        fun `Deve exibir os dias ocupados no calendário quando a tela de detalhes é aberta`() =
            runTest {
                loadSut(createPeriodoOcupadoReadModel(clienteId = clienteId))

                val loaded =
                    sut.uiState.value.shouldBeInstanceOf<PeriodoOcupadoDetailsUiState.Loaded>()

                loaded.occupiedDatesGrouped.values.flatten().map { it.periodId }
                    .distinct() shouldBeEqualTo
                    listOf(periodoOcupadoId)
                loaded.occupiedDatesGrouped.values.flatten().map { it.dayOfMonth } shouldBeEqualTo
                    listOf("10", "11", "12", "13")
            }

        @Test
        fun `Deve voltar à tela anterior quando a tela de detalhes é aberta, dado que o Período Ocupado não existe mais`() =
            runTest {
                every { periodoOcupadoDetailsReadDataSourceMock.watchPeriodoOcupado(periodoOcupadoId) } returns
                    flowOf(AppResult.Success(null))

                sut.uiEvents.test {
                    sut.init()

                    awaitItem() shouldBeEqualTo PeriodoOcupadoDetailsViewModel.UiEvent.NavigateUp
                }
            }

        @Test
        fun `Deve informar falha quando a tela de detalhes é aberta, dado que o armazenamento local falha`() =
            runTest {
                every { periodoOcupadoDetailsReadDataSourceMock.watchPeriodoOcupado(periodoOcupadoId) } returns
                    flowOf(AppResult.Error(ApplicationError.Unknown))

                sut.uiEvents.test {
                    sut.init()

                    awaitItem() shouldBeEqualTo
                        PeriodoOcupadoDetailsViewModel.UiEvent.ShowErrorBottomSheet(ApplicationError.Unknown)
                }
            }

        @Test
        fun `Deve observar o Período Ocupado uma única vez quando a tela chama init novamente`() =
            runTest {
                every { periodoOcupadoDetailsReadDataSourceMock.watchPeriodoOcupado(periodoOcupadoId) } returns
                    flowOf(AppResult.Success(createPeriodoOcupadoReadModel(clienteId = clienteId)))

                sut.init()
                sut.init()

                verify(exactly = 1) {
                    periodoOcupadoDetailsReadDataSourceMock.watchPeriodoOcupado(periodoOcupadoId)
                }
            }

        @Test
        fun `Deve pular a confirmação de check-out quando o Corretor marcou para não exibi-la mais`() =
            runTest {
                coEvery { plainLocalStorageMock.readPreferences() } returns AppResult.Success(
                    flowOf(PlainPreferences(mustNotShowCheckOutDialogAnymore = true)),
                )
                loadSut(createPeriodoOcupadoReadModel(clienteId = clienteId))

                sut.mustNotShowCheckOutDialog shouldBeEqualTo true
            }

        @Test
        fun `Deve exibir a confirmação de check-out quando o Corretor nunca marcou para não exibi-la mais`() =
            runTest {
                loadSut(createPeriodoOcupadoReadModel(clienteId = clienteId))

                sut.mustNotShowCheckOutDialog shouldBeEqualTo false
            }
    }

    @Nested
    @DisplayName("deletePeriodoOcupado")
    inner class DeletePeriodoOcupadoTests {
        @Test
        fun `Deve excluir o Período Ocupado e confirmar quando a exclusão é solicitada`() =
            runTest {
                loadSut(createPeriodoOcupadoReadModel(clienteId = clienteId))
                coEvery { estadiaSharedWriteDataSourceMock.delete(any()) } returns
                    AppResult.Success(Unit)

                sut.uiEvents.test {
                    sut.deletePeriodoOcupado()

                    awaitItem() shouldBeEqualTo
                        PeriodoOcupadoDetailsViewModel.UiEvent.FinishPeriodoOcupadoDelete
                }
                coVerify { estadiaSharedWriteDataSourceMock.delete(periodoOcupadoId) }
            }

        @Test
        fun `Deve informar falha quando o Período Ocupado é excluído, dado que o armazenamento local falha`() =
            runTest {
                loadSut(createPeriodoOcupadoReadModel(clienteId = clienteId))
                coEvery { estadiaSharedWriteDataSourceMock.delete(any()) } returns
                    AppResult.Error(ApplicationError.Unknown)

                sut.uiEvents.test {
                    sut.deletePeriodoOcupado()

                    awaitItem() shouldBeEqualTo
                        PeriodoOcupadoDetailsViewModel.UiEvent.ShowErrorBottomSheet(ApplicationError.Unknown)
                }
            }

        @Test
        fun `Deve ignorar exclusão quando solicitada, dado que o Período Ocupado ainda não foi carregado`() =
            runTest {
                sut.deletePeriodoOcupado()

                coVerify(exactly = 0) { estadiaSharedWriteDataSourceMock.delete(any()) }
            }
    }

    @Nested
    @DisplayName("registerEstadiaCheckIn")
    inner class RegisterEstadiaCheckInTests {
        @Test
        fun `Deve registrar o check-in e confirmar quando o check-in é registrado`() = runTest {
            loadSut(createPeriodoOcupadoReadModel(clienteId = clienteId))
            coEvery { estadiaSharedWriteDataSourceMock.registerCheckIn(any()) } returns
                AppResult.Success(Unit)

            sut.uiEvents.test {
                sut.registerEstadiaCheckIn()

                awaitItem() shouldBeEqualTo
                    PeriodoOcupadoDetailsViewModel.UiEvent.RegisterCheckInSuccess
            }
            coVerify { estadiaSharedWriteDataSourceMock.registerCheckIn(periodoOcupadoId) }
        }

        @Test
        fun `Deve informar falha quando o check-in é registrado, dado que o armazenamento local falha`() =
            runTest {
                loadSut(createPeriodoOcupadoReadModel(clienteId = clienteId))
                coEvery { estadiaSharedWriteDataSourceMock.registerCheckIn(any()) } returns
                    AppResult.Error(ApplicationError.Unknown)

                sut.uiEvents.test {
                    sut.registerEstadiaCheckIn()

                    awaitItem() shouldBeEqualTo
                        PeriodoOcupadoDetailsViewModel.UiEvent.ShowErrorBottomSheet(ApplicationError.Unknown)
                }
            }

        @Test
        fun `Deve ignorar o check-in quando solicitado, dado que o Período Ocupado ainda não foi carregado`() =
            runTest {
                sut.registerEstadiaCheckIn()

                coVerify(exactly = 0) { estadiaSharedWriteDataSourceMock.registerCheckIn(any()) }
            }
    }

    @Nested
    @DisplayName("undoRegisterEstadiaCheckIn")
    inner class UndoRegisterEstadiaCheckInTests {
        @Test
        fun `Deve desfazer o check-in quando o Corretor desfaz o registro do check-in`() = runTest {
            loadSut(createPeriodoOcupadoReadModel(clienteId = clienteId))
            coEvery { estadiaSharedWriteDataSourceMock.undoRegisterCheckIn(any()) } returns
                AppResult.Success(Unit)

            sut.undoRegisterEstadiaCheckIn()

            coVerify { estadiaSharedWriteDataSourceMock.undoRegisterCheckIn(periodoOcupadoId) }
        }
    }

    @Nested
    @DisplayName("registerEstadiaCheckOut")
    inner class RegisterEstadiaCheckOutTests {
        @Test
        fun `Deve registrar o check-out do Cliente da Estadia e confirmar quando o check-out é registrado`() =
            runTest {
                loadSut(createPeriodoOcupadoReadModel(clienteId = clienteId))
                coEvery { registerEstadiaCheckOutMock(any(), any()) } returns AppResult.Success(Unit)
                coEvery { plainLocalStorageMock.savePreferences(any()) } returns
                    AppResult.Success(Unit)

                sut.uiEvents.test {
                    sut.registerEstadiaCheckOut()

                    awaitItem() shouldBeEqualTo
                        PeriodoOcupadoDetailsViewModel.UiEvent.RegisterCheckOutSuccess
                }
                coVerify { registerEstadiaCheckOutMock(periodoOcupadoId, clienteId) }
            }

        @Test
        fun `Deve guardar a preferência de não exibir a confirmação quando o check-out é registrado com a opção marcada`() =
            runTest {
                loadSut(createPeriodoOcupadoReadModel(clienteId = clienteId))
                coEvery { registerEstadiaCheckOutMock(any(), any()) } returns AppResult.Success(Unit)
                val savedTransform = slot<(PlainPreferences) -> PlainPreferences>()
                coEvery { plainLocalStorageMock.savePreferences(capture(savedTransform)) } returns
                    AppResult.Success(Unit)

                sut.registerEstadiaCheckOut(mustNotShowCheckOutDialogAnymore = true)

                savedTransform.captured(PlainPreferences())
                    .mustNotShowCheckOutDialogAnymore shouldBeEqualTo true
            }

        @Test
        fun `Deve informar falha quando o check-out é registrado, dado que o armazenamento local falha`() =
            runTest {
                loadSut(createPeriodoOcupadoReadModel(clienteId = clienteId))
                coEvery { registerEstadiaCheckOutMock(any(), any()) } returns
                    AppResult.Error(ApplicationError.Unknown)
                coEvery { plainLocalStorageMock.savePreferences(any()) } returns
                    AppResult.Success(Unit)

                sut.uiEvents.test {
                    sut.registerEstadiaCheckOut()

                    awaitItem() shouldBeEqualTo
                        PeriodoOcupadoDetailsViewModel.UiEvent.ShowErrorBottomSheet(ApplicationError.Unknown)
                }
            }

        @Test
        fun `Deve ignorar o check-out quando solicitado, dado que o Período Ocupado ainda não foi carregado`() =
            runTest {
                sut.registerEstadiaCheckOut()

                coVerify(exactly = 0) { registerEstadiaCheckOutMock(any(), any()) }
            }
    }

    @Nested
    @DisplayName("undoRegisterEstadiaCheckOut")
    inner class UndoRegisterEstadiaCheckOutTests {
        @Test
        fun `Deve desfazer o check-out do Cliente da Estadia quando o Corretor desfaz o registro do check-out`() =
            runTest {
                loadSut(createPeriodoOcupadoReadModel(clienteId = clienteId))
                coEvery { undoRegisterEstadiaCheckOutMock(any(), any()) } returns
                    AppResult.Success(Unit)

                sut.undoRegisterEstadiaCheckOut()

                coVerify { undoRegisterEstadiaCheckOutMock(periodoOcupadoId, clienteId) }
            }
    }

    private fun loadSut(periodoOcupado: PeriodoOcupadoReadModel) {
        every { periodoOcupadoDetailsReadDataSourceMock.watchPeriodoOcupado(periodoOcupadoId) } returns
            flowOf(AppResult.Success(periodoOcupado))

        sut.init()
    }

    private fun createPeriodoOcupadoReadModel(clienteId: Long?): PeriodoOcupadoReadModel {
        val checkIn = AppDateTime(LocalDateTime.of(2030, 1, 10, 14, 30))
        val checkOut = checkIn.plusDays(3).withHourMinute(11, 0)

        return PeriodoOcupadoReadModel(
            id = periodoOcupadoId,
            clienteId = clienteId,
            imovel = ImovelReadModel(
                id = faker.random.nextLong(bound = 9999),
                mainPictureUriString = null,
                neighborhood = faker.random.nextUUID(),
                streetAddress = faker.random.nextUUID(),
                number = null,
                type = ImovelType.Apartment,
            ),
            cliente = clienteId?.let {
                ClienteReadModel(id = it, name = faker.random.nextUUID(), city = null)
            },
            vehicleMake = null,
            vehicleColor = null,
            vehicleLicensePlate = null,
            guests = null,
            checkInDateTime = checkIn,
            checkInHourMinute = checkIn.hour to checkIn.minute,
            checkOutDateTime = checkOut,
            checkOutHourMinute = checkOut.hour to checkOut.minute,
            isAutoCheckIn = false,
            isAutoCheckOut = false,
            totalPrice = null,
            commission = null,
            observations = null,
            isCheckInDone = false,
            isCheckOutDone = false,
            files = persistentListOf(),
            movimentacoesFinanceiras = persistentListOf(),
        )
    }
}
