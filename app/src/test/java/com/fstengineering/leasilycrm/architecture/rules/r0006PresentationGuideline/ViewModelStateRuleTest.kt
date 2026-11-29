package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ViewModelStateRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o fluxo mutável quando a tela o expõe`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    val a = MutableStateFlow(1)\n" +
                    "    val b: StateFlow<Int> = MutableSharedFlow<Int>()\n" +
                    "}\n",
            )

            val result = ViewModelStateRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(exposed("a"), exposed("b"))
        }

        @Test
        fun `Deve aceitar o fluxo mutável quando ele é privado ou está fora da tela`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    private val _a = MutableStateFlow(1)\n" +
                    "    val a = _a.asStateFlow()\n" +
                    "    fun init() {\n" +
                    "        val local = MutableStateFlow(1)\n" +
                    "        _a.update { local.value }\n" +
                    "        if (_a.value == 1) savedStateHandle[\"a\"] = 1\n" +
                    "    }\n" +
                    "}\n",
            )
            plant(
                dir,
                "foo.application",
                "Store",
                "class Store { val a = MutableStateFlow(1)\n" +
                    " fun b() { a.value = 2 } }\n",
            )

            val result = ViewModelStateRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar a escrita direta quando a tela atribui o valor do fluxo`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    fun init() { _a.value = 1 }\n" +
                    "}\n",
            )

            val result = ViewModelStateRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(written("_a"))
        }

        @Test
        fun `Deve reportar o estado da tela quando o tipo não é um estado com carregamento e carregado`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation.models",
                "BarUiState",
                "sealed interface BarUiState { data object Loading : BarUiState }\n" +
                    "data class BazUiState(val a: Int)\n",
            )
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "import com.fstengineering.leasilycrm.foo.presentation.models.BarUiState\n" +
                    "class FooViewModel : ViewModel() {\n" +
                    "    val uiState: StateFlow<BarUiState> = _a.asStateFlow()\n" +
                    "}\n",
            )
            plant(
                dir,
                "foo.presentation",
                "BazViewModel",
                "import com.fstengineering.leasilycrm.foo.presentation.models.BazUiState\n" +
                    "class BazViewModel : ViewModel() {\n" +
                    "    val uiState: StateFlow<BazUiState> = _a.asStateFlow()\n" +
                    "}\n",
            )
            plant(
                dir,
                "foo.presentation",
                "QuxViewModel",
                "class QuxViewModel : ViewModel() {\n" +
                    "    val uiState = _a.asStateFlow()\n" +
                    "}\n",
            )

            val result = ViewModelStateRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(state("BazViewModel"), state("FooViewModel"), state("QuxViewModel"))
        }

        @Test
        fun `Deve aceitar o estado da tela quando o tipo homônimo importado tem carregamento e carregado`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation.models",
                "BarUiState",
                "sealed interface BarUiState {\n" +
                    "    data object Loading : BarUiState\n" +
                    "    data class Loaded(val a: Int) : BarUiState\n" +
                    "}\n",
            )
            plant(
                dir,
                "other.presentation.models",
                "BarUiState",
                "sealed interface BarUiState\n",
            )
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "import com.fstengineering.leasilycrm.foo.presentation.models.BarUiState\n" +
                    "class FooViewModel : ViewModel() {\n" +
                    "    val uiState: StateFlow<BarUiState> = _a.asStateFlow()\n" +
                    "}\n",
            )

            val result = ViewModelStateRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar a tela quando a base é escrita por extenso`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "BarViewModel",
                "class BarViewModel : androidx.lifecycle.ViewModel() {\n" +
                    "    val a = MutableStateFlow(1)\n" +
                    "}\n",
            )

            val result = ViewModelStateRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(exposed("a").replace("Foo", "Bar"))
        }

        @Test
        fun `Deve reportar o fluxo mutável quando a tela o expõe por outro nome`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    private val _a = MutableStateFlow(1)\n" +
                    "    val a = _a\n" +
                    "    val b get() = this._a\n" +
                    "    val c: StateFlow<Int> = _a\n" +
                    "    val d: StateFlow<Int> get() {\n" +
                    "        return _a\n" +
                    "    }\n" +
                    "}\n",
            )

            val result = ViewModelStateRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("a", "b", "c", "d").map { exposed(it) }
        }

        @Test
        fun `Deve aceitar o fluxo derivado quando ele expõe só a leitura`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    private val _a = MutableStateFlow(1)\n" +
                    "    val a = _a.asStateFlow()\n" +
                    "    val b = _a.map { it }\n" +
                    "    val c get() = _a.value\n" +
                    "    fun init() {\n" +
                    "        val local = _a\n" +
                    "        if (_a.value <= 1 || _a.value != 2 || _a.value >= 3) return\n" +
                    "    }\n" +
                    "}\n",
            )

            val result = ViewModelStateRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar a escrita quando a tela altera o valor sem atualização atômica`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    fun init() {\n" +
                    "        _a.value += 1\n" +
                    "        _b.value++\n" +
                    "        _c.emit(1)\n" +
                    "        _d.tryEmit(1)\n" +
                    "    }\n" +
                    "}\n",
            )

            val result = ViewModelStateRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(written("_a"), written("_b"), emitted("emit"), emitted("tryEmit"))
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, pkg: String, name: String, content: String) {
        val full = "com.fstengineering.leasilycrm.$pkg"
        File(dir, "src/main/java/${full.replace('.', '/')}/$name.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $full\n\n$content\n")
    }

    private fun exposed(name: String) =
        "FooViewModel.kt: o fluxo mutável `$name` deve ser privado; exponha `asStateFlow()`"

    private fun written(name: String) =
        "FooViewModel.kt: a tela não deve atribuir `$name.value`; use `$name.update { }`"

    private fun state(viewModel: String) =
        "$viewModel.kt: `uiState` deve declarar o tipo `StateFlow<T>`, com `T` `sealed interface` " +
            "que tem `Loading` e `Loaded`"

    private fun emitted(api: String) =
        "FooViewModel.kt: a tela não deve usar `$api`; use `update { }` no estado e `trySend` " +
            "no evento"
}
