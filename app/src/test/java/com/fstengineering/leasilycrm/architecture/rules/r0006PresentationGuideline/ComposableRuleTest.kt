package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ComposableRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a API quando ela é do Material 2 ou ignora o ciclo de vida`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "FooScreen",
                "import androidx.compose.material.Text\n" +
                    "import androidx.compose.material.icons.Icons\n" +
                    "import androidx.compose.material3.Card\n" +
                    "@Composable\n" +
                    "fun FooScreen() { val a by viewModel.uiState.collectAsState() }\n",
            )

            val result = ComposableRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "FooScreen.kt: `androidx.compose.material` não deve ser importado, salvo `icons`; " +
                    "use `material3`",
                "FooScreen.kt: o estado deve ser lido com `collectAsStateWithLifecycle`, não " +
                    "`collectAsState`",
            )
        }

        @Test
        fun `Deve reportar o parâmetro quando o filho recebe o State em vez do valor`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "Child",
                "@Composable\n" +
                    "private fun Child(a: State<Int>, b: MutableState<String>?, c: IntState) { }\n" +
                    "@Composable\n" +
                    "private fun Other(d: Lifecycle.State, e: Address.State) { }\n",
            )

            val result = ComposableRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("a", "b", "c").map {
                "Child.kt: `Child` deve receber o valor de `$it`, não o `State`"
            }
        }

        @Test
        fun `Deve reportar o modifier quando o componente não pode ser posicionado`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "Foo",
                "@Composable\n" +
                    "fun Absent(a: Int) { }\n" +
                    "@Composable\n" +
                    "fun Required(modifier: Modifier) { }\n" +
                    "@Composable\n" +
                    "fun Late(a: Int = 1, modifier: Modifier = Modifier) { }\n" +
                    "@Composable\n" +
                    "fun Expression() = Column { }\n",
            )

            val result = ComposableRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("Absent", "Expression", "Late", "Required").map {
                "Foo.kt: `$it` deve declarar `modifier: Modifier = Modifier` como primeiro " +
                    "parâmetro com valor padrão"
            }
        }

        @Test
        fun `Deve aceitar o componente quando ele dispensa o modifier ou o declara primeiro`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "Foo",
                "@Composable\n" +
                    "fun FooScreen() { }\n" +
                    "@Composable\n" +
                    "fun AppTheme(content: @Composable () -> Unit) { }\n" +
                    "@Composable\n" +
                    "fun color(): Color = Color.Red\n" +
                    "@Composable\n" +
                    "fun Foo(a: Int, onClick: () -> Unit, modifier: Modifier = Modifier, b: Int = 1) { }\n" +
                    "@Composable\n" +
                    "private fun Bar() { }\n" +
                    "fun helper(state: State<Int>) { }\n",
            )

            val result = ComposableRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar a ordem quando a função auxiliar vem antes de um componente`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "Foo",
                "private fun format() = 1\n" +
                    "@Composable\n" +
                    "private fun Foo() { }\n",
            )
            plant(
                dir,
                "Bar",
                "@Composable\n" +
                    "private fun Bar() { fun local() = 1 }\n" +
                    "@Composable\n" +
                    "private fun Baz() { }\n" +
                    "private fun format() = 1\n",
            )

            val result = ComposableRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "Foo.kt: `format` deve vir depois dos `@Composable` do arquivo",
            )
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
