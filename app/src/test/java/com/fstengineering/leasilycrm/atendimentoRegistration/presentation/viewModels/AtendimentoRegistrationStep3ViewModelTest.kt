package com.fstengineering.leasilycrm.atendimentoRegistration.presentation.viewModels

import app.cash.turbine.test
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.models.AtendimentoDraftFormUiState
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.models.InteracaoDraftFormUiState
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.models.fields.InteracaoField
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.viewModels.AtendimentoRegistrationStep3ViewModel.UiEvent
import com.fstengineering.leasilycrm.core.domain.providers.AppDateProvider
import com.fstengineering.leasilycrm.core.domain.utils.DomainError
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate
import com.fstengineering.leasilycrm.core.presentation.utils.uiMappers.toInlineMessage
import com.fstengineering.leasilycrm.testUtils.annotations.ViewModelTest
import com.fstengineering.leasilycrm.testUtils.faker
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.amshove.kluent.shouldNotBeNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.LocalDate

@ViewModelTest
class AtendimentoRegistrationStep3ViewModelTest {
    private val dateProviderMock: AppDateProvider = mockk(relaxUnitFun = true)

    private val sut = AtendimentoRegistrationStep3ViewModel(dateProvider = dateProviderMock)

    private val today = AppDate(date = LocalDate.of(2026, 3, 10))

    @BeforeEach
    fun setUp() {
        every { dateProviderMock.now() } returns today
    }

    @Nested
    @DisplayName("onOpenInteracaoForm")
    inner class OnOpenInteracaoFormTests {
        @Test
        fun `Deve abrir o formulário de Interação vazio com a data de hoje quando o Corretor adiciona uma Interação`() {
            sut.onOpenInteracaoForm()

            sut.interacaoForm.value shouldBeEqualTo InteracaoDraftFormUiState.Loaded(
                id = null,
                date = today,
                title = "",
                description = null,
            )
        }
    }

    @Nested
    @DisplayName("onEditInteracao")
    inner class OnEditInteracaoTests {
        @Test
        fun `Deve abrir o formulário com a Interação escolhida quando o Corretor edita uma Interação`() {
            val interacao = createFakeInteracaoDraftFormUiState()

            sut.onEditInteracao(interacao)

            sut.interacaoForm.value shouldBeEqualTo interacao
        }
    }

    @Nested
    @DisplayName("onInteracaoFormChange")
    inner class OnInteracaoFormChangeTests {
        @Test
        fun `Deve limpar o erro do título quando o Corretor altera o título, dado que havia erro`() {
            sut.onOpenInteracaoForm()
            sut.validateInteracaoForm(atendimentoForm = createAtendimentoForm())
            val form = sut.interacaoForm.value.shouldNotBeNull()

            sut.onInteracaoFormChange(form.copy(title = faker.random.nextUUID()))

            sut.formErrors.value.errors[InteracaoField.Title].shouldBeNull()
        }
    }

    @Nested
    @DisplayName("clearInteracaoForm")
    inner class ClearInteracaoFormTests {
        @Test
        fun `Deve concluir o cadastro de uma Interação nova quando o Corretor fecha a edição e adiciona outra Interação`() =
            runTest {
                val storedInteracao = createFakeInteracaoDraftFormUiState()
                val newInteracao = InteracaoDraftFormUiState.Loaded(
                    id = null,
                    date = today,
                    title = faker.random.nextUUID(),
                    description = null,
                )
                sut.onEditInteracao(interacao = storedInteracao)
                sut.clearInteracaoForm()

                sut.onOpenInteracaoForm()
                sut.onInteracaoFormChange(newForm = newInteracao)

                sut.uiEvents.test {
                    sut.validateInteracaoForm(atendimentoForm = createAtendimentoForm(storedInteracao))

                    awaitItem() shouldBeEqualTo UiEvent.FinishInteracaoCreate(interacao = newInteracao)
                }
            }
    }

    @Nested
    @DisplayName("validateInteracaoForm")
    inner class ValidateInteracaoFormTests {
        @Test
        fun `Deve concluir o cadastro com a Interação informada quando o Corretor adiciona uma Interação, dado que data e título são válidos`() =
            runTest {
                val interacao = InteracaoDraftFormUiState.Loaded(
                    id = null,
                    date = today,
                    title = faker.random.nextUUID(),
                    description = null,
                )
                sut.onOpenInteracaoForm()
                sut.onInteracaoFormChange(newForm = interacao)

                sut.uiEvents.test {
                    sut.validateInteracaoForm(atendimentoForm = createAtendimentoForm())

                    awaitItem() shouldBeEqualTo UiEvent.FinishInteracaoCreate(interacao)
                }
            }

        @Test
        fun `Deve concluir a edição com a Interação alterada e a mensagem de sucesso quando o Corretor edita uma Interação, dado que os dados são válidos`() =
            runTest {
                val storedInteracao = createFakeInteracaoDraftFormUiState()
                val editedInteracao = storedInteracao.copy(title = faker.random.nextUUID())

                sut.onEditInteracao(interacao = storedInteracao)
                sut.onInteracaoFormChange(newForm = editedInteracao)

                sut.uiEvents.test {
                    sut.validateInteracaoForm(atendimentoForm = createAtendimentoForm(storedInteracao))

                    awaitItem() shouldBeEqualTo UiEvent.FinishInteracaoEdit(
                        interacaoBeforeEdit = storedInteracao,
                        interacao = editedInteracao,
                        messageId = R.string.edit_atendimento_interacao_success_message,
                    )
                }
            }

        @Test
        fun `Deve informar que nada mudou quando o Corretor edita uma Interação, dado que a Interação não foi alterada`() =
            runTest {
                val storedInteracao = createFakeInteracaoDraftFormUiState()
                sut.onEditInteracao(interacao = storedInteracao)

                sut.uiEvents.test {
                    sut.validateInteracaoForm(atendimentoForm = createAtendimentoForm(storedInteracao))

                    awaitItem() shouldBeEqualTo UiEvent.FinishInteracaoEdit(
                        interacaoBeforeEdit = storedInteracao,
                        interacao = storedInteracao,
                        messageId = R.string.no_data_changed_success_message,
                    )
                }
            }

        @Test
        fun `Deve exibir erro no título sem concluir o cadastro quando o Corretor adiciona uma Interação, dado que o título está vazio`() =
            runTest {
                sut.onOpenInteracaoForm()

                sut.uiEvents.test {
                    sut.validateInteracaoForm(atendimentoForm = createAtendimentoForm())

                    expectNoEvents()
                }
                sut.formErrors.value.errors[InteracaoField.Title] shouldBeEqualTo
                    DomainError.InteracaoTitle.Required.toInlineMessage()
            }
    }

    private fun createFakeInteracaoDraftFormUiState() = InteracaoDraftFormUiState.Loaded(
        id = faker.random.nextInt(bound = 9999).toLong(),
        date = today,
        title = faker.random.nextUUID(),
        description = faker.random.nextUUID(),
    )

    private fun createAtendimentoForm(vararg interacoes: InteracaoDraftFormUiState.Loaded) =
        AtendimentoDraftFormUiState.Loaded.empty(
            clienteId = faker.random.nextInt(bound = 9999).toLong(),
            clienteName = faker.random.nextUUID(),
        ).copy(interacoes = persistentListOf(*interacoes))
}
