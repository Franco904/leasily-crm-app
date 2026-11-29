package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ViewModelContractRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o bloco de inicialização quando a tela carrega na construção`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    init {\n" +
                    "        load()\n" +
                    "    }\n" +
                    "}\n",
            )

            val result = ViewModelContractRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(initBlock())
        }

        @Test
        fun `Deve reportar o método público quando ele devolve algo ou suspende`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    fun a(): Int { return 1 }\n" +
                    "    fun b() = viewModelScope.launch { }\n" +
                    "    suspend fun c() { }\n" +
                    "    override fun d(x: (Int) -> Unit = {}): Boolean = true\n" +
                    "}\n",
            )

            val result = ViewModelContractRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("a", "b", "c", "d").map { contract(it) }
        }

        @Test
        fun `Deve aceitar o método quando ele é público sem retorno ou privado`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    val total get() = 1\n" +
                    "    fun init() {\n" +
                    "        val x = 1\n" +
                    "    }\n" +
                    "    fun a(\n" +
                    "        b: (Int) -> Unit = {},\n" +
                    "        c: Int = 1,\n" +
                    "    ): Unit { }\n" +
                    "    private fun d(): Int = 1\n" +
                    "    private suspend fun e() { }\n" +
                    "    protected override fun f(): Int = 1\n" +
                    "    sealed interface UiEvent {\n" +
                    "        data object ShowA : UiEvent { fun g() = 1 }\n" +
                    "    }\n" +
                    "}\n",
            )
            plant(
                dir,
                "foo.application",
                "Bar",
                "class Bar { fun a() = 1\n" +
                    " fun getB() = 1\n" +
                    " init { } }\n",
            )

            val result = ViewModelContractRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar a função quando a tela a nomeia como leitura que devolve`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    private fun getImovel() { }\n" +
                    "}\n",
            )

            val result = ViewModelContractRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(getter("getImovel"))
        }

        @Test
        fun `Deve reportar a rota e a fábrica quando elas estão fora da injeção de dependência`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "Route",
                "import androidx.navigation.toRoute\n" +
                    "fun a(handle: SavedStateHandle) = handle.toRoute<Int>()\n",
            )
            plant(
                dir,
                "foo.presentation",
                "Factory",
                "class Factory : ViewModelProvider.Factory\n",
            )

            val result = ViewModelContractRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "Factory.kt: o app não deve declarar `ViewModelProvider.Factory`; registre a tela no módulo de injeção",
                "Route.kt: `toRoute` deve ficar nos pacotes `di` e no composition root",
            )
        }

        @Test
        fun `Deve aceitar a rota quando ela está na injeção de dependência ou no composition root`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.di",
                "ViewModelModule",
                "val a = handle.toRoute<Int>()\n",
            )
            File(dir, "src/main/java/com/fstengineering/leasilycrm/MainActivity.kt")
                .writeText("package com.fstengineering.leasilycrm\n\nval b = entry.toRoute<Int>()\n")

            val result = ViewModelContractRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar a fábrica quando ela é criada pela função de montagem`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "Factory",
                "val a = viewModelFactory { }\n",
            )

            val result = ViewModelContractRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "Factory.kt: o app não deve declarar `ViewModelProvider.Factory`; registre a tela no módulo de injeção",
            )
        }

        @Test
        fun `Deve reportar a tela quando ela pode ser base de outra`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "abstract class A : ViewModel()\n" +
                    "open class B : ViewModel()\n" +
                    "sealed class C : androidx.lifecycle.ViewModel()\n",
            )

            val result = ViewModelContractRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("A", "B", "C").map {
                "FooViewModel.kt: a tela `$it` não deve ser base de outra; estenda `ViewModel` " +
                    "direto e extraia o que é comum para uma classe própria"
            }
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, pkg: String, name: String, content: String) {
        val full = "com.fstengineering.leasilycrm.$pkg"
        File(dir, "src/main/java/${full.replace('.', '/')}/$name.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $full\n\n$content\n")
    }

    private fun initBlock() =
        "FooViewModel.kt: a tela não deve ter bloco `init`; carregue em `fun init()` público"

    private fun contract(name: String) =
        "FooViewModel.kt: o método público `$name` deve ter corpo em bloco, retornar `Unit` e " +
            "não ser `suspend`"

    private fun getter(name: String) =
        "FooViewModel.kt: a tela não deve declarar `$name`; use `load…` para ler ou uma " +
            "propriedade para derivar"
}
