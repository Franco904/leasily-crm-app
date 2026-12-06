package com.fstengineering.leasilycrm.periodosOcupados.presentation

import app.cash.turbine.test
import com.fstengineering.leasilycrm.core.application.models.EstadiaCheckInCheckOutCountsReadModel
import com.fstengineering.leasilycrm.core.application.useCases.RegisterEstadiaCheckOutUseCase
import com.fstengineering.leasilycrm.core.application.useCases.UndoRegisterEstadiaCheckOutUseCase
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.infra.dataSources.database.EstadiaSharedReadDataSource
import com.fstengineering.leasilycrm.core.infra.dataSources.database.EstadiaSharedWriteDataSource
import com.fstengineering.leasilycrm.core.infra.localStorage.interfaces.LocalStorage
import com.fstengineering.leasilycrm.core.infra.localStorage.plain.PlainPreferences
import com.fstengineering.leasilycrm.core.presentation.models.PeriodoOcupadoFilterType
import com.fstengineering.leasilycrm.periodosOcupados.application.models.PeriodoOcupadoListReadModel
import com.fstengineering.leasilycrm.periodosOcupados.infra.dataSources.PeriodosOcupadosReadDataSource
import com.fstengineering.leasilycrm.periodosOcupados.presentation.mappers.toPeriodoOcupadoListItemUiState
import com.fstengineering.leasilycrm.periodosOcupados.presentation.models.PeriodoOcupadoListItemUiState
import com.fstengineering.leasilycrm.periodosOcupados.presentation.models.PeriodosOcupadosUiState
import com.fstengineering.leasilycrm.testUtils.annotations.ViewModelTest
import com.fstengineering.leasilycrm.testUtils.faker
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

@ViewModelTest
class PeriodosOcupadosViewModelTest {
    private val registerEstadiaCheckOutMock: RegisterEstadiaCheckOutUseCase =
        mockk(relaxUnitFun = true)
    private val undoRegisterEstadiaCheckOutMock: UndoRegisterEstadiaCheckOutUseCase =
        mockk(relaxUnitFun = true)
    private val estadiaSharedWriteDataSourceMock: EstadiaSharedWriteDataSource =
        mockk(relaxUnitFun = true)
    private val plainLocalStorageMock: LocalStorage<PlainPreferences> = mockk(relaxUnitFun = true)
    private val periodosOcupadosReadDataSourceMock: PeriodosOcupadosReadDataSource =
        mockk(relaxUnitFun = true)
    private val estadiaSharedReadDataSourceMock: EstadiaSharedReadDataSource =
        mockk(relaxUnitFun = true)

    private val sut = PeriodosOcupadosViewModel(
        registerEstadiaCheckOutUseCase = registerEstadiaCheckOutMock,
        undoRegisterEstadiaCheckOutUseCase = undoRegisterEstadiaCheckOutMock,
        estadiaSharedWriteDataSource = estadiaSharedWriteDataSourceMock,
        plainLocalStorage = plainLocalStorageMock,
        periodosOcupadosReadDataSource = periodosOcupadosReadDataSourceMock,
        estadiaSharedReadDataSource = estadiaSharedReadDataSourceMock,
    )

    private val checkIn = AppDateTime(LocalDateTime.of(2030, 1, 10, 14, 30))

    private val upcomingReadModel =
        createFakePeriodoOcupado(id = 1, clienteId = 10, checkIn = checkIn)
    private val inProgressReadModel = createFakePeriodoOcupado(
        id = 2,
        clienteId = 11,
        checkIn = checkIn.plusDays(1),
        isCheckInDone = true,
    )
    private val finishedReadModel = createFakePeriodoOcupado(
        id = 3,
        clienteId = 12,
        checkIn = checkIn.plusDays(2),
        isCheckInDone = true,
        isCheckOutDone = true,
    )
    private val periodoIndisponivelReadModel =
        createFakePeriodoOcupado(id = 4, clienteId = null, checkIn = checkIn.plusDays(3))

    private val upcoming = upcomingReadModel.toPeriodoOcupadoListItemUiState()
    private val inProgress = inProgressReadModel.toPeriodoOcupadoListItemUiState()
    private val finished = finishedReadModel.toPeriodoOcupadoListItemUiState()
    private val periodoIndisponivel = periodoIndisponivelReadModel.toPeriodoOcupadoListItemUiState()

    @BeforeEach
    fun setUp() {
        coEvery { plainLocalStorageMock.readPreferences() } returns
            AppResult.Success(flowOf(PlainPreferences()))
        every { estadiaSharedReadDataSourceMock.watchCheckInCheckOutPendentesCounts() } returns
            flowOf(
                AppResult.Success(
                    EstadiaCheckInCheckOutCountsReadModel(
                        estadiasAbleToCheckInCount = 0,
                        estadiasAbleToCheckOutCount = 0,
                    )
                )
            )
        every { periodosOcupadosReadDataSourceMock.watchPeriodosOcupados() } returns
            flowOf(AppResult.Success(listOf(finishedReadModel, upcomingReadModel, periodoIndisponivelReadModel, inProgressReadModel)))
    }

    @Nested
    @DisplayName("init")
    inner class InitTests {
        @Test
        fun `Deve listar as Estadias aguardando check-in quando a tela é aberta`() = runTest {
            sut.init()

            sut.uiState.value shouldBeEqualTo loaded(upcoming)
        }

        @Test
        fun `Deve exibir o carregamento quando a tela é aberta, antes da listagem chegar`() =
            runTest {
                every { periodosOcupadosReadDataSourceMock.watchPeriodosOcupados() } returns
                    MutableSharedFlow()

                sut.init()

                sut.uiState.value shouldBeEqualTo PeriodosOcupadosUiState.Loading
            }

        @Test
        fun `Deve exibir a listagem vazia quando a tela é aberta, dado que nenhum Período Ocupado está registrado`() =
            runTest {
                every { periodosOcupadosReadDataSourceMock.watchPeriodosOcupados() } returns
                    flowOf(AppResult.Success(emptyList()))

                sut.init()

                sut.uiState.value shouldBeEqualTo loaded()
            }

        @Test
        fun `Deve exibir os dados da Estadia no cartão quando a tela é aberta`() = runTest {
            sut.init()

            sut.uiState.value shouldBeEqualTo loaded(
                PeriodoOcupadoListItemUiState(
                    id = upcomingReadModel.id,
                    clienteId = upcomingReadModel.clienteId,
                    clienteName = upcomingReadModel.clienteName,
                    imovelType = upcomingReadModel.imovelType,
                    imovelNeighborhood = upcomingReadModel.imovelNeighborhood,
                    checkInDateTime = upcomingReadModel.checkInDateTime,
                    checkInHourMinute = upcomingReadModel.checkInHourMinute,
                    checkOutDateTime = upcomingReadModel.checkOutDateTime,
                    checkOutHourMinute = upcomingReadModel.checkOutHourMinute,
                    isAutoCheckIn = upcomingReadModel.isAutoCheckIn,
                    isAutoCheckOut = upcomingReadModel.isAutoCheckOut,
                    isCheckInDone = upcomingReadModel.isCheckInDone,
                    isCheckOutDone = upcomingReadModel.isCheckOutDone,
                    isPeriodoIndisponivel = false,
                ),
            )
        }

        @Test
        fun `Deve exibir os contadores de check-in e check-out pendentes quando a tela é aberta`() =
            runTest {
                every { estadiaSharedReadDataSourceMock.watchCheckInCheckOutPendentesCounts() } returns
                    flowOf(
                        AppResult.Success(
                            EstadiaCheckInCheckOutCountsReadModel(
                                estadiasAbleToCheckInCount = 2,
                                estadiasAbleToCheckOutCount = 3,
                            )
                        )
                    )

                sut.init()

                sut.estadiasAbleToCheckInCount.value shouldBeEqualTo 2
                sut.estadiasAbleToCheckOutCount.value shouldBeEqualTo 3
            }

        @Test
        fun `Deve exibir a confirmação de check-out quando o Corretor não marcou para ocultá-la`() =
            runTest {
                coEvery { plainLocalStorageMock.readPreferences() } returns AppResult.Success(
                    flowOf(PlainPreferences(mustNotShowCheckOutDialogAnymore = false)),
                )

                sut.init()

                sut.mustNotShowCheckOutDialog shouldBeEqualTo false
            }

        @Test
        fun `Deve informar falha quando a tela é aberta, dado que o armazenamento local falha`() =
            runTest {
                every { periodosOcupadosReadDataSourceMock.watchPeriodosOcupados() } returns
                    flowOf(AppResult.Error(ApplicationError.Unknown))

                sut.uiEvents.test {
                    sut.init()

                    awaitItem() shouldBeEqualTo
                        PeriodosOcupadosViewModel.UiEvent.ShowErrorBottomSheet(ApplicationError.Unknown)
                }
                sut.uiState.value shouldBeEqualTo PeriodosOcupadosUiState.Loading
            }

        @Test
        fun `Deve observar os Períodos Ocupados uma única vez quando a tela é aberta novamente`() =
            runTest {
                sut.init()
                sut.init()

                verify(exactly = 1) { periodosOcupadosReadDataSourceMock.watchPeriodosOcupados() }
            }
    }

    @Nested
    @DisplayName("deleteEstadia")
    inner class DeleteEstadiaTests {
        @Test
        fun `Deve excluir o Período Ocupado selecionado e confirmar quando a exclusão é confirmada`() =
            runTest {
                coEvery { estadiaSharedWriteDataSourceMock.delete(any()) } returns
                    AppResult.Success(Unit)
                sut.onDeleteEstadia(upcoming)

                sut.uiEvents.test {
                    sut.deleteEstadia()

                    awaitItem() shouldBeEqualTo
                        PeriodosOcupadosViewModel.UiEvent.FinishPeriodoOcupadoDelete
                }
                coVerify { estadiaSharedWriteDataSourceMock.delete(upcoming.id) }
            }

        @Test
        fun `Deve informar falha quando a exclusão é confirmada, dado que o armazenamento local falha`() =
            runTest {
                coEvery { estadiaSharedWriteDataSourceMock.delete(any()) } returns
                    AppResult.Error(ApplicationError.Unknown)
                sut.onDeleteEstadia(upcoming)

                sut.uiEvents.test {
                    sut.deleteEstadia()

                    awaitItem() shouldBeEqualTo
                        PeriodosOcupadosViewModel.UiEvent.ShowErrorBottomSheet(ApplicationError.Unknown)
                    expectNoEvents()
                }
            }

        @Test
        fun `Deve ignorar exclusão quando confirmada, dado que nenhum Período Ocupado foi selecionado`() =
            runTest {
                sut.deleteEstadia()

                coVerify(exactly = 0) { estadiaSharedWriteDataSourceMock.delete(any()) }
            }
    }

    @Nested
    @DisplayName("registerEstadiaCheckIn")
    inner class RegisterEstadiaCheckInTests {
        @Test
        fun `Deve registrar o check-in e confirmar quando o check-in é registrado`() = runTest {
            coEvery { estadiaSharedWriteDataSourceMock.registerCheckIn(any()) } returns
                AppResult.Success(Unit)

            sut.uiEvents.test {
                sut.registerEstadiaCheckIn(upcoming)

                awaitItem() shouldBeEqualTo
                    PeriodosOcupadosViewModel.UiEvent.RegisterCheckInSuccess
                cancelAndIgnoreRemainingEvents()
            }
            coVerify { estadiaSharedWriteDataSourceMock.registerCheckIn(upcoming.id) }
        }

        @Test
        fun `Deve exibir as Estadias em andamento quando o check-in é registrado`() = runTest {
            coEvery { estadiaSharedWriteDataSourceMock.registerCheckIn(any()) } returns
                AppResult.Success(Unit)

            sut.registerEstadiaCheckIn(upcoming)
            advanceUntilIdle()

            sut.currentPeriodoOcupadoFilterType.value shouldBeEqualTo
                PeriodoOcupadoFilterType.UpcomingCheckOut
        }

        @Test
        fun `Deve informar falha quando o check-in é registrado, dado que o armazenamento local falha`() =
            runTest {
                coEvery { estadiaSharedWriteDataSourceMock.registerCheckIn(any()) } returns
                    AppResult.Error(ApplicationError.Unknown)

                sut.uiEvents.test {
                    sut.registerEstadiaCheckIn(upcoming)

                    awaitItem() shouldBeEqualTo
                        PeriodosOcupadosViewModel.UiEvent.ShowErrorBottomSheet(ApplicationError.Unknown)
                }
            }
    }

    @Nested
    @DisplayName("registerEstadiaCheckOut")
    inner class RegisterEstadiaCheckOutTests {
        @Test
        fun `Deve registrar o check-out do Cliente da Estadia e confirmar quando o check-out é registrado`() =
            runTest {
                coEvery { registerEstadiaCheckOutMock(any(), any()) } returns AppResult.Success(Unit)
                coEvery { plainLocalStorageMock.savePreferences(any()) } returns
                    AppResult.Success(Unit)
                sut.onRegisterEstadiaCheckOut(inProgress)

                sut.uiEvents.test {
                    sut.registerEstadiaCheckOut()

                    awaitItem() shouldBeEqualTo
                        PeriodosOcupadosViewModel.UiEvent.RegisterCheckOutSuccess
                    cancelAndIgnoreRemainingEvents()
                }
                coVerify { registerEstadiaCheckOutMock(inProgress.id, inProgress.clienteId) }
            }

        @Test
        fun `Deve exibir as Estadias finalizadas quando o check-out é registrado`() = runTest {
            coEvery { registerEstadiaCheckOutMock(any(), any()) } returns AppResult.Success(Unit)
            coEvery { plainLocalStorageMock.savePreferences(any()) } returns AppResult.Success(Unit)
            sut.onRegisterEstadiaCheckOut(inProgress)

            sut.registerEstadiaCheckOut()
            advanceUntilIdle()

            sut.currentPeriodoOcupadoFilterType.value shouldBeEqualTo
                PeriodoOcupadoFilterType.Finished
        }

        @Test
        fun `Deve guardar a preferência de não exibir a confirmação quando o check-out é registrado com a opção marcada`() =
            runTest {
                coEvery { registerEstadiaCheckOutMock(any(), any()) } returns AppResult.Success(Unit)
                val savedTransform = slot<(PlainPreferences) -> PlainPreferences>()
                coEvery { plainLocalStorageMock.savePreferences(capture(savedTransform)) } returns
                    AppResult.Success(Unit)
                sut.onRegisterEstadiaCheckOut(inProgress)

                sut.registerEstadiaCheckOut(mustNotShowCheckOutDialogAnymore = true)

                savedTransform.captured(PlainPreferences())
                    .mustNotShowCheckOutDialogAnymore shouldBeEqualTo true
            }

        @Test
        fun `Deve informar falha quando o check-out é registrado, dado que o armazenamento local falha`() =
            runTest {
                coEvery { registerEstadiaCheckOutMock(any(), any()) } returns
                    AppResult.Error(ApplicationError.Unknown)
                coEvery { plainLocalStorageMock.savePreferences(any()) } returns
                    AppResult.Success(Unit)
                sut.onRegisterEstadiaCheckOut(inProgress)

                sut.uiEvents.test {
                    sut.registerEstadiaCheckOut()

                    awaitItem() shouldBeEqualTo
                        PeriodosOcupadosViewModel.UiEvent.ShowErrorBottomSheet(ApplicationError.Unknown)
                }
            }

        @Test
        fun `Deve ignorar o check-out quando solicitado, dado que nenhuma Estadia foi selecionada`() =
            runTest {
                sut.registerEstadiaCheckOut()

                coVerify(exactly = 0) { registerEstadiaCheckOutMock(any(), any()) }
            }
    }

    @Nested
    @DisplayName("onPause")
    inner class OnPauseTests {
        @Test
        fun `Deve carregar a listagem de novo quando a tela volta depois de pausar`() =
            runTest {
                sut.init()

                sut.onPause()
                sut.init()

                verify(exactly = 2) { periodosOcupadosReadDataSourceMock.watchPeriodosOcupados() }
            }

        @Test
        fun `Deve ignorar a listagem antiga quando a tela volta depois de pausar`() =
            runTest {
                val staleListing =
                    MutableSharedFlow<AppResult<List<PeriodoOcupadoListReadModel>>>(extraBufferCapacity = 1)
                every { periodosOcupadosReadDataSourceMock.watchPeriodosOcupados() } returnsMany
                    listOf(staleListing, emptyFlow())
                sut.init()
                sut.onPause()
                sut.init()

                staleListing.tryEmit(AppResult.Success(listOf(upcomingReadModel)))

                sut.uiState.value shouldBeEqualTo PeriodosOcupadosUiState.Loading
            }

        @Test
        fun `Deve ignorar os contadores antigos quando a tela volta depois de pausar`() =
            runTest {
                val staleCounts =
                    MutableSharedFlow<AppResult<EstadiaCheckInCheckOutCountsReadModel>>(extraBufferCapacity = 1)
                every { estadiaSharedReadDataSourceMock.watchCheckInCheckOutPendentesCounts() } returnsMany
                    listOf(staleCounts, emptyFlow())
                sut.init()
                sut.onPause()
                sut.init()

                staleCounts.tryEmit(
                    AppResult.Success(
                        EstadiaCheckInCheckOutCountsReadModel(
                            estadiasAbleToCheckInCount = 5,
                            estadiasAbleToCheckOutCount = 6,
                        )
                    )
                )

                sut.estadiasAbleToCheckInCount.value shouldBeEqualTo 0
                sut.estadiasAbleToCheckOutCount.value shouldBeEqualTo 0
            }

        @Test
        fun `Deve ignorar a preferência antiga quando a tela volta depois de pausar`() =
            runTest {
                val stalePreferences = MutableSharedFlow<PlainPreferences>(extraBufferCapacity = 1)
                coEvery { plainLocalStorageMock.readPreferences() } returnsMany listOf(
                    AppResult.Success(stalePreferences),
                    AppResult.Success(emptyFlow()),
                )
                sut.init()
                sut.onPause()
                sut.init()

                stalePreferences.tryEmit(PlainPreferences(mustNotShowCheckOutDialogAnymore = false))

                sut.mustNotShowCheckOutDialog shouldBeEqualTo true
            }
    }

    @Nested
    @DisplayName("onEstadiaFilterTypeChange")
    inner class OnEstadiaFilterTypeChangeTests {
        @Test
        fun `Deve listar as Estadias em andamento quando o filtro de check-out é selecionado`() =
            runTest {
                sut.init()

                sut.onEstadiaFilterTypeChange(PeriodoOcupadoFilterType.UpcomingCheckOut)

                sut.uiState.value shouldBeEqualTo loaded(inProgress)
            }

        @Test
        fun `Deve listar as Estadias finalizadas quando o filtro de finalizadas é selecionado`() =
            runTest {
                sut.init()

                sut.onEstadiaFilterTypeChange(PeriodoOcupadoFilterType.Finished)

                sut.uiState.value shouldBeEqualTo loaded(finished)
            }

        @Test
        fun `Deve exibir o carregamento antes da nova listagem quando o filtro é trocado`() =
            runTest {
                val listing =
                    MutableSharedFlow<AppResult<List<PeriodoOcupadoListReadModel>>>(extraBufferCapacity = 1)
                every { periodosOcupadosReadDataSourceMock.watchPeriodosOcupados() } returns listing
                sut.init()
                listing.emit(AppResult.Success(listOf(upcomingReadModel, inProgressReadModel)))

                sut.uiState.test {
                    awaitItem() shouldBeEqualTo loaded(upcoming)

                    sut.onEstadiaFilterTypeChange(PeriodoOcupadoFilterType.UpcomingCheckOut)
                    awaitItem() shouldBeEqualTo PeriodosOcupadosUiState.Loading

                    listing.emit(AppResult.Success(listOf(upcomingReadModel, inProgressReadModel)))
                    awaitItem() shouldBeEqualTo loaded(inProgress)
                }
            }

        @Test
        fun `Deve manter a listagem sem carregamento quando o banco emite uma nova listagem`() =
            runTest {
                val listing =
                    MutableSharedFlow<AppResult<List<PeriodoOcupadoListReadModel>>>(extraBufferCapacity = 1)
                every { periodosOcupadosReadDataSourceMock.watchPeriodosOcupados() } returns listing
                sut.init()
                listing.emit(AppResult.Success(listOf(upcomingReadModel)))

                val laterUpcomingReadModel =
                    createFakePeriodoOcupado(id = 5, clienteId = 13, checkIn = checkIn.plusDays(4))

                sut.uiState.test {
                    awaitItem() shouldBeEqualTo loaded(upcoming)

                    listing.emit(AppResult.Success(listOf(upcomingReadModel, laterUpcomingReadModel)))

                    awaitItem() shouldBeEqualTo
                        loaded(upcoming, laterUpcomingReadModel.toPeriodoOcupadoListItemUiState())
                }
            }

        @Test
        fun `Deve listar os Períodos indisponíveis quando o filtro de Períodos indisponíveis é selecionado`() =
            runTest {
                sut.init()

                sut.onEstadiaFilterTypeChange(PeriodoOcupadoFilterType.PeriodoIndisponivel)

                sut.uiState.value shouldBeEqualTo loaded(periodoIndisponivel)
            }

        @Test
        fun `Deve listar todos os Períodos Ocupados do check-in mais recente ao mais antigo quando o filtro de todos é selecionado`() =
            runTest {
                sut.init()

                sut.onEstadiaFilterTypeChange(PeriodoOcupadoFilterType.All)

                sut.uiState.value shouldBeEqualTo loaded(periodoIndisponivel, finished, inProgress, upcoming)
            }
    }

    @Nested
    @DisplayName("onDeleteEstadia")
    inner class OnDeleteEstadiaTests {
        @Test
        fun `Deve exibir a confirmação de exclusão quando um Período Ocupado é selecionado para exclusão`() =
            runTest {
                sut.onDeleteEstadia(upcoming)

                sut.periodoOcupadoToDelete.value shouldBeEqualTo upcoming
            }

        @Test
        fun `Deve ocultar a confirmação de exclusão quando a exclusão é cancelada`() = runTest {
            sut.onDeleteEstadia(upcoming)

            sut.onDeleteEstadia(estadia = null)

            sut.periodoOcupadoToDelete.value shouldBeEqualTo null
        }
    }

    @Nested
    @DisplayName("undoRegisterEstadiaCheckIn")
    inner class UndoRegisterEstadiaCheckInTests {
        @Test
        fun `Deve desfazer o check-in da última Estadia quando o Corretor desfaz o registro do check-in`() =
            runTest {
                coEvery { estadiaSharedWriteDataSourceMock.registerCheckIn(any()) } returns
                    AppResult.Success(Unit)
                coEvery { estadiaSharedWriteDataSourceMock.undoRegisterCheckIn(any()) } returns
                    AppResult.Success(Unit)
                sut.registerEstadiaCheckIn(upcoming)

                sut.undoRegisterEstadiaCheckIn()

                coVerify { estadiaSharedWriteDataSourceMock.undoRegisterCheckIn(upcoming.id) }
            }
    }

    @Nested
    @DisplayName("onRegisterEstadiaCheckOut")
    inner class OnRegisterEstadiaCheckOutTests {
        @Test
        fun `Deve registrar o check-out da Estadia selecionada quando o check-out é registrado`() =
            runTest {
                coEvery { registerEstadiaCheckOutMock(any(), any()) } returns AppResult.Success(Unit)
                coEvery { plainLocalStorageMock.savePreferences(any()) } returns
                    AppResult.Success(Unit)

                sut.onRegisterEstadiaCheckOut(finished)
                sut.registerEstadiaCheckOut()

                coVerify { registerEstadiaCheckOutMock(finished.id, finished.clienteId) }
            }
    }

    @Nested
    @DisplayName("undoRegisterEstadiaCheckOut")
    inner class UndoRegisterEstadiaCheckOutTests {
        @Test
        fun `Deve desfazer o check-out do Cliente da Estadia quando o Corretor desfaz o registro do check-out`() =
            runTest {
                coEvery { undoRegisterEstadiaCheckOutMock(any(), any()) } returns
                    AppResult.Success(Unit)
                sut.onRegisterEstadiaCheckOut(inProgress)

                sut.undoRegisterEstadiaCheckOut()

                coVerify { undoRegisterEstadiaCheckOutMock(inProgress.id, inProgress.clienteId) }
            }
    }

    private fun loaded(vararg periodosOcupados: PeriodoOcupadoListItemUiState) =
        PeriodosOcupadosUiState.Loaded(persistentListOf(*periodosOcupados))

    private fun createFakePeriodoOcupado(
        id: Long,
        clienteId: Long?,
        checkIn: AppDateTime,
        isCheckInDone: Boolean = false,
        isCheckOutDone: Boolean = false,
    ): PeriodoOcupadoListReadModel {
        val checkOut = checkIn.plusDays(3)

        return PeriodoOcupadoListReadModel(
            id = id,
            clienteId = clienteId,
            clienteName = clienteId?.let { faker.random.nextUUID() },
            imovelType = null,
            imovelNeighborhood = null,
            checkInDateTime = checkIn,
            checkInHourMinute = checkIn.hour to checkIn.minute,
            checkOutDateTime = checkOut,
            checkOutHourMinute = checkOut.hour to checkOut.minute,
            isAutoCheckIn = false,
            isAutoCheckOut = false,
            isCheckInDone = isCheckInDone,
            isCheckOutDone = isCheckOutDone,
        )
    }
}
