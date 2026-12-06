package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation

import app.cash.turbine.test
import com.fstengineering.leasilycrm.Destinations
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.core.infra.sharedStorage.SharedStorage
import com.fstengineering.leasilycrm.core.presentation.models.ClienteUiState
import com.fstengineering.leasilycrm.core.presentation.models.ImovelCardUiState
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ClienteReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoIndisponivelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.ReadEstadiaUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.ReadSelectableImoveisUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.ClienteReadDataSource
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.EstadiaWriteDataSource
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.ImovelReadDataSource
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.PeriodoIndisponivelWriteDataSource
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.PeriodoOcupadoRegistrationReadDataSource
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.PeriodoOcupadoRegistrationViewModel.UiEvent
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.EstadiaFileUiState
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoField
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoFormUiState
import com.fstengineering.leasilycrm.testUtils.annotations.ViewModelTest
import com.fstengineering.leasilycrm.testUtils.faker
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.amshove.kluent.shouldBeNull
import org.amshove.kluent.shouldNotBeNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDateTime

@ViewModelTest
class PeriodoOcupadoRegistrationViewModelTest {
    private val readEstadiaMock: ReadEstadiaUseCase = mockk(relaxUnitFun = true)
    private val periodoOcupadoRegistrationReadDataSourceMock:
        PeriodoOcupadoRegistrationReadDataSource = mockk(relaxUnitFun = true)
    private val readSelectableImoveisMock: ReadSelectableImoveisUseCase =
        mockk(relaxUnitFun = true)
    private val estadiaWriteDataSourceMock: EstadiaWriteDataSource = mockk(relaxUnitFun = true)
    private val periodoIndisponivelWriteDataSourceMock: PeriodoIndisponivelWriteDataSource =
        mockk(relaxUnitFun = true)
    private val imovelReadDataSourceMock: ImovelReadDataSource = mockk(relaxUnitFun = true)
    private val clienteReadDataSourceMock: ClienteReadDataSource = mockk(relaxUnitFun = true)
    private val sharedStorageMock: SharedStorage = mockk(relaxUnitFun = true)

    private val imovelId = faker.random.nextInt(bound = 9999).toLong() + 1
    private val clienteId = faker.random.nextInt(bound = 9999).toLong() + 1
    private val estadiaId = faker.random.nextInt(bound = 9999).toLong() + 1

    @BeforeEach
    fun setUp() {
        coEvery { readEstadiaMock(any()) } returns AppResult.Success(createEmptyEstadia())
        coEvery { readSelectableImoveisMock(any(), any()) } returns
            AppResult.Success(persistentListOf())
        coEvery { clienteReadDataSourceMock.getClientesWithoutEstadiaAtiva(any(), any()) } returns
            AppResult.Success(emptyList())
    }

    @Nested
    @DisplayName("init")
    inner class InitTests {
        @Test
        fun `Deve exibir formulário vazio de Estadia quando a Estadia é cadastrada`() = runTest {
            val sut = createSut()

            sut.draftFormUiState.test {
                awaitItem() shouldBeEqualTo PeriodoOcupadoFormUiState.Loading

                sut.init()

                awaitItem().shouldBeInstanceOf<PeriodoOcupadoFormUiState.Loaded.Estadia>()
                    .id.shouldBeNull()
            }
        }

        @Test
        fun `Deve exibir a Estadia armazenada quando a Estadia é editada`() = runTest {
            coEvery { readEstadiaMock(estadiaId) } returns
                AppResult.Success(createStoredEstadia(observations = "Chega tarde"))
            val sut = createSut(periodoOcupadoId = estadiaId)

            sut.init()

            val form =
                sut.loadedForm().shouldBeInstanceOf<PeriodoOcupadoFormUiState.Loaded.Estadia>()
            form.id shouldBeEqualTo estadiaId
            form.observations shouldBeEqualTo "Chega tarde"
        }

        @Test
        fun `Deve exibir o Período indisponível armazenado quando o Período indisponível é editado`() =
            runTest {
                coEvery {
                    periodoOcupadoRegistrationReadDataSourceMock.getPeriodoIndisponivel(estadiaId)
                } returns AppResult.Success(createStoredPeriodoIndisponivel(observations = "Reforma"))
                val sut = createSut(periodoOcupadoId = estadiaId, isPeriodoIndisponivel = true)

                sut.init()

                val form = sut.loadedForm()
                    .shouldBeInstanceOf<PeriodoOcupadoFormUiState.Loaded.PeriodoIndisponivel>()
                form.id shouldBeEqualTo estadiaId
                form.imovel?.id shouldBeEqualTo imovelId
                form.observations shouldBeEqualTo "Reforma"
            }

        @Test
        fun `Deve exibir formulário vazio de Período indisponível sem ler o armazenamento quando o Período indisponível é cadastrado`() =
            runTest {
                val sut = createSut(isPeriodoIndisponivel = true)

                sut.init()

                sut.loadedForm()
                    .shouldBeInstanceOf<PeriodoOcupadoFormUiState.Loaded.PeriodoIndisponivel>()
                    .id.shouldBeNull()
                coVerify(exactly = 0) {
                    periodoOcupadoRegistrationReadDataSourceMock.getPeriodoIndisponivel(any())
                }
            }

        @Test
        fun `Deve informar falha quando o Período indisponível é editado, dado que a leitura falha`() =
            runTest {
                coEvery {
                    periodoOcupadoRegistrationReadDataSourceMock.getPeriodoIndisponivel(estadiaId)
                } returns AppResult.Error(ApplicationError.Unknown)
                val sut = createSut(periodoOcupadoId = estadiaId, isPeriodoIndisponivel = true)

                sut.uiEvents.test {
                    sut.init()

                    awaitItem() shouldBeEqualTo UiEvent.ShowErrorBottomSheet(ApplicationError.Unknown)
                }
            }

        @Test
        fun `Deve preencher o Imóvel e o Hóspede quando a Estadia é cadastrada a partir deles`() =
            runTest {
                coEvery { imovelReadDataSourceMock.getImovel(imovelId) } returns
                    AppResult.Success(createImovelReadModel())
                coEvery { clienteReadDataSourceMock.getCliente(clienteId) } returns
                    AppResult.Success(ClienteReadModel(clienteId, "Maria", city = null))
                val sut = createSut(imovelId = imovelId, clienteId = clienteId)

                sut.init()

                val form = sut.loadedForm()
                    .shouldBeInstanceOf<PeriodoOcupadoFormUiState.Loaded.Estadia>()
                form.imovel?.id shouldBeEqualTo imovelId
                form.cliente?.id shouldBeEqualTo clienteId
            }

        @Test
        fun `Deve informar falha quando a Estadia é lida, dado que o armazenamento local falha`() =
            runTest {
                coEvery { readEstadiaMock(any()) } returns AppResult.Error(ApplicationError.Unknown)
                val sut = createSut()

                sut.uiEvents.test {
                    sut.init()

                    awaitItem() shouldBeEqualTo UiEvent.ShowErrorBottomSheet(ApplicationError.Unknown)
                }
            }

        @Test
        fun `Deve listar Imóveis e Hóspedes selecionáveis quando a tela é aberta`() = runTest {
            coEvery { readSelectableImoveisMock(null, null) } returns
                AppResult.Success(persistentListOf(createImovelReadModel()))
            coEvery {
                clienteReadDataSourceMock.getClientesWithoutEstadiaAtiva(null, null)
            } returns AppResult.Success(listOf(ClienteReadModel(clienteId, "Maria", city = null)))
            val sut = createSut()

            sut.init()
            advanceTimeBy(600)

            sut.imoveis.value.map { it.id } shouldBeEqualTo listOf(imovelId)
            sut.clientes.value.map { it.id } shouldBeEqualTo listOf(clienteId)
        }

        @Test
        fun `Deve carregar dados uma única vez quando a tela é aberta mais de uma vez`() = runTest {
            val sut = createSut()

            sut.init()
            sut.init()

            coVerify(exactly = 1) { readEstadiaMock(null) }
        }
    }

    @Nested
    @DisplayName("onImovelSearchInputChange")
    inner class OnImovelSearchInputChangeTests {
        @Test
        fun `Deve buscar Imóveis pelo texto digitado quando a digitação pausa`() = runTest {
            val sut = createSut(periodoOcupadoId = estadiaId)
            sut.init()

            sut.onImovelSearchInputChange("Campeche")
            advanceTimeBy(600)

            coVerify(exactly = 1) { readSelectableImoveisMock("Campeche", estadiaId) }
        }

        @Test
        fun `Deve listar todos os Imóveis quando o texto digitado é apagado`() = runTest {
            val sut = createSut()
            sut.init()
            advanceTimeBy(600)

            sut.onImovelSearchInputChange("Campeche")
            advanceTimeBy(600)

            sut.onImovelSearchInputChange("   ")
            advanceTimeBy(600)

            coVerify(exactly = 2) { readSelectableImoveisMock(null, null) }
        }
    }

    @Nested
    @DisplayName("onClienteSearchInputChange")
    inner class OnClienteSearchInputChangeTests {
        @Test
        fun `Deve buscar Hóspedes pelo texto digitado quando a digitação pausa`() = runTest {
            val sut = createSut()
            sut.init()

            sut.onClienteSearchInputChange("Maria")
            advanceTimeBy(600)

            coVerify(exactly = 1) {
                clienteReadDataSourceMock.getClientesWithoutEstadiaAtiva("Maria", null)
            }
        }

        @Test
        fun `Deve incluir o Hóspede da Estadia editada na busca quando a Estadia é editada`() =
            runTest {
                coEvery { readEstadiaMock(estadiaId) } returns
                    AppResult.Success(createStoredEstadia())
                val sut = createSut(periodoOcupadoId = estadiaId)
                sut.init()

                sut.onClienteSearchInputChange("Maria")
                advanceTimeBy(600)

                coVerify(exactly = 1) {
                    clienteReadDataSourceMock.getClientesWithoutEstadiaAtiva("Maria", clienteId)
                }
            }
    }

    @Nested
    @DisplayName("onOwnedEstadiaFormChange")
    inner class OnOwnedEstadiaFormChangeTests {
        @Test
        fun `Deve exibir os dados informados quando o formulário da Estadia é alterado`() =
            runTest {
                val sut = createSut()
                sut.init()
                val form = sut.loadedEstadiaForm().copy(vehicleMake = faker.random.nextUUID())

                sut.onOwnedEstadiaFormChange(form)

                sut.draftFormUiState.value shouldBeEqualTo form
            }

        @Test
        fun `Deve guardar texto opcional em branco como ausente quando o formulário da Estadia é alterado`() =
            runTest {
                val sut = createSut()
                sut.init()

                sut.onOwnedEstadiaFormChange(
                    sut.loadedEstadiaForm().copy(
                        vehicleMake = "  ",
                        vehicleColor = "",
                        vehicleLicensePlate = " ",
                        observations = "",
                    ),
                )

                val form = sut.loadedEstadiaForm()

                form.vehicleMake.shouldBeNull()
                form.vehicleColor.shouldBeNull()
                form.vehicleLicensePlate.shouldBeNull()

                form.observations.shouldBeNull()
            }

        @Test
        fun `Deve limpar o erro do campo alterado quando o formulário da Estadia é alterado, dado que o campo estava inválido`() =
            runTest {
                val sut = createSut()
                sut.init()

                sut.saveEstadia()
                advanceTimeBy(200)
                sut.formErrors.value.errors[PeriodoOcupadoField.Cliente].shouldNotBeNull()

                sut.onOwnedEstadiaFormChange(
                    sut.loadedEstadiaForm().copy(cliente = createClienteUiState()),
                )

                sut.formErrors.value.errors[PeriodoOcupadoField.Cliente].shouldBeNull()
            }
    }

    @Nested
    @DisplayName("onPeriodoIndisponivelFormChange")
    inner class OnPeriodoIndisponivelFormChangeTests {
        @Test
        fun `Deve exibir os dados informados quando o formulário do Período indisponível é alterado`() =
            runTest {
                val sut = createSut(isPeriodoIndisponivel = true)
                sut.init()
                val form = sut.loadedForm()
                    .shouldBeInstanceOf<PeriodoOcupadoFormUiState.Loaded.PeriodoIndisponivel>()
                    .copy(observations = "Manutenção")

                sut.onPeriodoIndisponivelFormChange(form)

                sut.draftFormUiState.value shouldBeEqualTo form
            }

        @Test
        fun `Deve guardar observações em branco como ausentes quando o formulário do Período indisponível é alterado`() =
            runTest {
                val sut = createSut(isPeriodoIndisponivel = true)
                sut.init()
                val form = sut.loadedForm()
                    .shouldBeInstanceOf<PeriodoOcupadoFormUiState.Loaded.PeriodoIndisponivel>()

                sut.onPeriodoIndisponivelFormChange(form.copy(observations = "  "))

                sut.loadedForm()
                    .shouldBeInstanceOf<PeriodoOcupadoFormUiState.Loaded.PeriodoIndisponivel>()
                    .observations.shouldBeNull()
            }
    }

    @Nested
    @DisplayName("clearCommissionError")
    inner class ClearCommissionErrorTests {
        @Test
        fun `Deve limpar o erro da comissão quando a comissão é digitada, dado que ela estava inválida`() =
            runTest {
                val sut = createSut()
                sut.init()

                sut.saveEstadia()
                advanceTimeBy(200)
                sut.formErrors.value.errors[PeriodoOcupadoField.Commission].shouldNotBeNull()

                sut.clearCommissionError()

                sut.formErrors.value.errors[PeriodoOcupadoField.Commission].shouldBeNull()
            }
    }

    @Nested
    @DisplayName("onEstadiaFilePick")
    inner class OnEstadiaFilePickTests {
        @Test
        fun `Deve acrescentar o arquivo com o nome do armazenamento compartilhado quando o arquivo é escolhido`() =
            runTest {
                coEvery { sharedStorageMock.getFileName("content://contrato") } returns "contrato.pdf"
                val sut = createSut()
                sut.init()

                sut.onEstadiaFilePick("content://contrato", defaultFileName = "Desconhecido")

                sut.loadedEstadiaForm().files shouldBeEqualTo
                    persistentListOf(EstadiaFileUiState(uriString = "content://contrato", name = "contrato.pdf"))
            }

        @Test
        fun `Deve acrescentar o arquivo com o nome padrão quando o arquivo é escolhido, dado que ele não tem nome`() =
            runTest {
                coEvery { sharedStorageMock.getFileName("content://contrato") } returns null
                val sut = createSut()
                sut.init()

                sut.onEstadiaFilePick("content://contrato", defaultFileName = "Desconhecido")

                sut.loadedEstadiaForm().files.map { it.name } shouldBeEqualTo listOf("Desconhecido")
            }
    }

    @Nested
    @DisplayName("saveEstadia")
    inner class SaveEstadiaTests {
        @Test
        fun `Deve persistir a Estadia quando cadastrada, dado que os dados são válidos`() =
            runTest {
                coEvery { estadiaWriteDataSourceMock.save(any()) } returns AppResult.Success(Unit)
                val sut = createSut()
                sut.fillValidEstadiaForm()

                sut.uiEvents.test {
                    sut.saveEstadia()

                    awaitItem() shouldBeEqualTo UiEvent.FinishEstadiaCreate
                }
                coVerify(exactly = 1) {
                    estadiaWriteDataSourceMock.save(
                        match { it.id == null && it.imovelId == imovelId && it.clienteId == clienteId },
                    )
                }
            }

        @Test
        fun `Deve persistir a Estadia quando editada, dado que os dados foram alterados`() =
            runTest {
                coEvery { readEstadiaMock(estadiaId) } returns AppResult.Success(createStoredEstadia())
                coEvery { estadiaWriteDataSourceMock.save(any()) } returns AppResult.Success(Unit)

                val sut = createSut(periodoOcupadoId = estadiaId)
                sut.init()
                sut.onOwnedEstadiaFormChange(sut.loadedEstadiaForm().copy(observations = "Mudou"))

                sut.uiEvents.test {
                    sut.saveEstadia()

                    awaitItem() shouldBeEqualTo
                        UiEvent.FinishEstadiaEdit(messageId = R.string.edit_stay_success_message)
                }
                coVerify(exactly = 1) {
                    estadiaWriteDataSourceMock.save(
                        match { it.id == estadiaId && it.observations == "Mudou" },
                    )
                }
            }

        @Test
        fun `Deve informar que nada mudou sem persistir quando editada, dado que o formulário não foi alterado`() =
            runTest {
                coEvery { readEstadiaMock(estadiaId) } returns AppResult.Success(createStoredEstadia())
                val sut = createSut(periodoOcupadoId = estadiaId)
                sut.init()

                sut.uiEvents.test {
                    sut.saveEstadia()

                    awaitItem() shouldBeEqualTo
                        UiEvent.FinishEstadiaEdit(messageId = R.string.no_data_changed_success_message)
                }
                coVerify(exactly = 0) { estadiaWriteDataSourceMock.save(any()) }
            }

        @Test
        fun `Deve rolar até o primeiro campo inválido sem persistir quando cadastrada, dado que os dados são inválidos`() =
            runTest {
                val sut = createSut()
                sut.init()

                sut.uiEvents.test {
                    sut.saveEstadia()
                    advanceTimeBy(200)

                    awaitItem() shouldBeEqualTo UiEvent.ScrollToField(PeriodoOcupadoField.Imovel)
                }
                coVerify(exactly = 0) { estadiaWriteDataSourceMock.save(any()) }
            }

        @Test
        fun `Deve informar falha quando cadastrada, dado que o armazenamento local falha`() =
            runTest {
                coEvery { estadiaWriteDataSourceMock.save(any()) } returns
                    AppResult.Error(ApplicationError.Unknown)
                val sut = createSut()
                sut.fillValidEstadiaForm()

                sut.uiEvents.test {
                    sut.saveEstadia()

                    awaitItem() shouldBeEqualTo UiEvent.ShowErrorBottomSheet(ApplicationError.Unknown)
                }
            }

        @Test
        fun `Deve persistir o Período indisponível quando cadastrado, dado que os dados são válidos`() =
            runTest {
                coEvery { periodoIndisponivelWriteDataSourceMock.save(any()) } returns
                    AppResult.Success(Unit)
                val sut = createSut(isPeriodoIndisponivel = true)
                sut.fillValidPeriodoIndisponivelForm(observations = "Manutenção")

                sut.uiEvents.test {
                    sut.saveEstadia()

                    awaitItem() shouldBeEqualTo UiEvent.FinishEstadiaCreate
                }
                coVerify(exactly = 1) {
                    periodoIndisponivelWriteDataSourceMock.save(
                        match { it.imovelId == imovelId && it.observations == "Manutenção" },
                    )
                }
            }

        @Test
        fun `Deve rolar até o Imóvel sem persistir quando o Período indisponível é cadastrado, dado que o Imóvel não foi informado`() =
            runTest {
                val sut = createSut(isPeriodoIndisponivel = true)
                sut.init()

                sut.uiEvents.test {
                    sut.saveEstadia()
                    advanceTimeBy(200)

                    awaitItem() shouldBeEqualTo UiEvent.ScrollToField(PeriodoOcupadoField.Imovel)
                }
                coVerify(exactly = 0) { periodoIndisponivelWriteDataSourceMock.save(any()) }
            }

        @Test
        fun `Deve informar falha quando o Período indisponível é cadastrado, dado que o armazenamento local falha`() =
            runTest {
                coEvery { periodoIndisponivelWriteDataSourceMock.save(any()) } returns
                    AppResult.Error(ApplicationError.Unknown)
                val sut = createSut(isPeriodoIndisponivel = true)
                sut.fillValidPeriodoIndisponivelForm()

                sut.uiEvents.test {
                    sut.saveEstadia()

                    awaitItem() shouldBeEqualTo UiEvent.ShowErrorBottomSheet(ApplicationError.Unknown)
                }
            }
    }

    @Nested
    @DisplayName("onExit")
    inner class OnExitTests {
        @Test
        fun `Deve pedir confirmação quando a saída ocorre, dado que o novo formulário foi preenchido`() =
            runTest {
                val sut = createSut()
                sut.init()
                sut.onOwnedEstadiaFormChange(
                    sut.loadedEstadiaForm().copy(vehicleMake = faker.random.nextUUID()),
                )

                sut.uiEvents.test {
                    sut.onExit()

                    awaitItem() shouldBeEqualTo UiEvent.Exit(needConfirmation = true)
                }
            }

        @Test
        fun `Deve sair sem confirmação quando a saída ocorre, dado que o novo formulário está vazio`() =
            runTest {
                val sut = createSut()
                sut.init()

                sut.uiEvents.test {
                    sut.onExit()

                    awaitItem() shouldBeEqualTo UiEvent.Exit(needConfirmation = false)
                }
            }

        @Test
        fun `Deve sair sem confirmação quando a saída ocorre, dado que a Estadia editada não mudou`() =
            runTest {
                coEvery { readEstadiaMock(estadiaId) } returns AppResult.Success(createStoredEstadia())
                val sut = createSut(periodoOcupadoId = estadiaId)
                sut.init()

                sut.uiEvents.test {
                    sut.onExit()

                    awaitItem() shouldBeEqualTo UiEvent.Exit(needConfirmation = false)
                }
            }

        @Test
        fun `Deve pedir confirmação quando a saída ocorre, dado que a Estadia editada mudou`() =
            runTest {
                coEvery { readEstadiaMock(estadiaId) } returns AppResult.Success(createStoredEstadia())

                val sut = createSut(periodoOcupadoId = estadiaId)
                sut.init()
                sut.onOwnedEstadiaFormChange(sut.loadedEstadiaForm().copy(observations = "Mudou"))

                sut.uiEvents.test {
                    sut.onExit()

                    awaitItem() shouldBeEqualTo UiEvent.Exit(needConfirmation = true)
                }
            }
    }

    private suspend fun PeriodoOcupadoRegistrationViewModel.fillValidEstadiaForm() {
        init()
        onOwnedEstadiaFormChange(
            loadedEstadiaForm().copy(
                imovel = createImovelCardUiState(),
                cliente = createClienteUiState(),
                checkInDateTime = AppDateTime(LocalDateTime.of(2030, 1, 5, 0, 0)),
                checkInTime = 14 to 0,
                checkOutDateTime = AppDateTime(LocalDateTime.of(2030, 1, 10, 0, 0)),
                checkOutTime = 11 to 0,
                commission = AppDecimal(BigDecimal("100")),
            ),
        )
    }

    private suspend fun PeriodoOcupadoRegistrationViewModel.fillValidPeriodoIndisponivelForm(
        observations: String? = null,
    ) {
        init()
        onPeriodoIndisponivelFormChange(
            loadedForm()
                .shouldBeInstanceOf<PeriodoOcupadoFormUiState.Loaded.PeriodoIndisponivel>()
                .copy(
                    imovel = createImovelCardUiState(),
                    checkInDateTime = AppDateTime(LocalDateTime.of(2030, 1, 5, 0, 0)),
                    checkOutDateTime = AppDateTime(LocalDateTime.of(2030, 1, 10, 0, 0)),
                    observations = observations,
                ),
        )
    }

    private suspend fun PeriodoOcupadoRegistrationViewModel.loadedForm() =
        draftFormUiState.filterIsInstance<PeriodoOcupadoFormUiState.Loaded>().first()

    private suspend fun PeriodoOcupadoRegistrationViewModel.loadedEstadiaForm() =
        loadedForm().shouldBeInstanceOf<PeriodoOcupadoFormUiState.Loaded.Estadia>()

    private fun createSut(
        periodoOcupadoId: Long? = null,
        imovelId: Long? = null,
        clienteId: Long? = null,
        isPeriodoIndisponivel: Boolean = false,
    ) = PeriodoOcupadoRegistrationViewModel(
        route = Destinations.PeriodoOcupadoRegistration(
            periodoOcupadoId = periodoOcupadoId,
            imovelId = imovelId,
            clienteId = clienteId,
            isPeriodoIndisponivel = isPeriodoIndisponivel,
        ),
        readEstadia = readEstadiaMock,
        periodoOcupadoRegistrationReadDataSource = periodoOcupadoRegistrationReadDataSourceMock,
        readSelectableImoveis = readSelectableImoveisMock,
        estadiaWriteDataSource = estadiaWriteDataSourceMock,
        periodoIndisponivelWriteDataSource = periodoIndisponivelWriteDataSourceMock,
        imovelReadDataSource = imovelReadDataSourceMock,
        clienteReadDataSource = clienteReadDataSourceMock,
        sharedStorage = sharedStorageMock,
    )

    private fun createImovelReadModel() = ImovelReadModel(
        id = imovelId,
        type = ImovelType.Apartment,
        neighborhood = faker.random.nextUUID(),
        streetAddress = faker.random.nextUUID(),
        number = null,
        mainPictureUriString = null,
        occupiedDates = persistentSetOf(),
    )

    private fun createImovelCardUiState() = ImovelCardUiState(
        id = imovelId,
        mainPictureUriString = null,
        neighborhood = faker.random.nextUUID(),
        streetAddressAndNumber = faker.random.nextUUID(),
        type = ImovelType.Apartment,
    )

    private fun createClienteUiState() =
        ClienteUiState(id = clienteId, name = faker.random.nextUUID(), city = null)

    private fun createStoredEstadia(observations: String? = null): EstadiaReadModel {
        val checkIn = AppDateTime(LocalDateTime.of(2030, 1, 5, 14, 0))

        return createEmptyEstadia().copy(
            id = estadiaId,
            imovel = createImovelReadModel(),
            cliente = ClienteReadModel(clienteId, "Maria", city = null),
            guests = 2,
            checkInDateTime = checkIn,
            checkOutDateTime = checkIn.plusDays(3),
            isAutoCheckIn = false,
            isAutoCheckOut = false,
            commission = AppDecimal(BigDecimal("100")),
            files = persistentListOf(),
            observations = observations,
        )
    }

    private fun createEmptyEstadia() = EstadiaReadModel(
        id = null,
        createDateTime = null,
        imovel = null,
        cliente = null,
        vehicleMake = null,
        vehicleColor = null,
        vehicleLicensePlate = null,
        guests = null,
        checkInDateTime = null,
        checkOutDateTime = null,
        isAutoCheckIn = null,
        isAutoCheckOut = null,
        totalPrice = null,
        commission = null,
        files = null,
        observations = null,
    )

    private fun createStoredPeriodoIndisponivel(observations: String? = null): PeriodoIndisponivelReadModel {
        val checkIn = AppDateTime(LocalDateTime.of(2030, 1, 5, 12, 0))

        return PeriodoIndisponivelReadModel(
            id = estadiaId,
            createDateTime = checkIn,
            imovel = createImovelReadModel(),
            checkInDateTime = checkIn,
            checkOutDateTime = checkIn.plusDays(2),
            observations = observations,
        )
    }
}
