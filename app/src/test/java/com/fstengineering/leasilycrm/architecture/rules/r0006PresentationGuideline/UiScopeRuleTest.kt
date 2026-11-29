package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class UiScopeRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o escopo quando ele pertence ao ciclo de vida da Activity`(
            @TempDir dir: File,
        ) {
            plant(dir, "FooActivity", "fun a() { lifecycleScope.launch { } }\n")

            val result = UiScopeRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "FooActivity.kt: `lifecycleScope` e `MainScope` não são usados; lance no `viewModelScope`",
            )
        }

        @Test
        fun `Deve reportar o trabalho quando o escopo de composição chama a tela ou um colaborador`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "FooScreen",
                "@Composable\n" +
                    "fun a(reader: ImovelReadDataSource, parent: CoroutineScope) {\n" +
                    "    val manager = koinInject<CredentialManagerAdapter>()\n" +
                    "    parent.launch { manager.choose() }\n" +
                    "    val scope = rememberCoroutineScope()\n" +
                    "    scope.launch { viewModel.save() }\n" +
                    "    parent.launch(block = parentViewModel::load)\n" +
                    "    rememberCoroutineScope().async { reader.getImovel() }\n" +
                    "    scope.launch(Dispatchers.Main) { credentialAdapter.choose() }\n" +
                    "}\n",
            )

            val result = UiScopeRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "credentialAdapter",
                "manager",
                "parentViewModel",
                "reader",
                "viewModel",
            ).map {
                "FooScreen.kt: o `launch` de escopo de composição não deve usar `$it`; a tela " +
                    "lança no `viewModelScope`"
            }
        }

        @Test
        fun `Deve aceitar o escopo de composição quando ele só move a interface`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "FooScreen",
                "fun a() {\n" +
                    "    val scope = rememberCoroutineScope()\n" +
                    "    scope.launch { sheetState.hide() }.invokeOnCompletion { viewModel.close() }\n" +
                    "    LaunchedEffect(Unit) { viewModel.init() }\n" +
                    "    // scope.launch { viewModel.save() }\n" +
                    "}\n",
            )
            plant(
                dir,
                "FooViewModel",
                "fun b() { viewModelScope.launch { reader.getImovel() } }\n",
            )

            plant(
                dir,
                "FooReceiver",
                "class FooReceiver(private val scope: CoroutineScope) {\n" +
                    "    fun c() { scope.launch { dataSource.get() } }\n" +
                    "}\n",
            )

            val result = UiScopeRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, name: String, content: String) {
        val full = "com.fstengineering.leasilycrm.foo.presentation"
        File(dir, "src/main/java/${full.replace('.', '/')}/$name.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $full\n\n$content\n")
    }
}
