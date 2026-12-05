package com.fstengineering.leasilycrm.jumps

import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldNotBeEmpty
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.io.File

class JumpSpacingTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve apontar o salto quando há instrução colada acima`() {
            val source = """
                fun total(): Int {
                    val diarias = 3
                    return diarias
                }
            """.trimIndent()

            val result = JumpSpacing.violations(source)

            result shouldBeEqualTo listOf(3)
        }

        @Test
        fun `Deve apontar o salto quando há instrução colada abaixo`() {
            val source = """
                fun skip(diarias: List<Int>) {
                    for (diaria in diarias) {

                        continue
                        println(diaria)
                    }
                }
            """.trimIndent()

            val result = JumpSpacing.violations(source)

            result shouldBeEqualTo listOf(4)
        }

        @Test
        fun `Deve aceitar a falta de linha em branco quando a linha de cima termina em abertura de bloco ou seta, ou a de baixo começa em fechamento`() {
            val source = """
                fun total(): Int {
                    return 3
                }

                fun skip(diarias: List<Int>) {
                    diarias.forEach { diaria ->
                        return@forEach
                    }
                }

                fun first(): Int {
                    run { // primeira diária
                        return 1
                    }
                }
            """.trimIndent()

            val result = JumpSpacing.violations(source)

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve apontar cada guarda sem chaves quando elas estão coladas`() {
            val source = """
                fun validate(start: Int, end: Int) {
                    if (start < 0) return
                    if (end < start) throw IllegalStateException()
                }
            """.trimIndent()

            val result = JumpSpacing.violations(source)

            result shouldBeEqualTo listOf(2, 3)
        }

        @Test
        fun `Deve apontar o salto quando ele vem anotado ou rotulado`() {
            val source = """
                fun total(diarias: Int): Int {
                    println(diarias)
                    @Marker return diarias
                }

                fun skip(diarias: Int) {
                    println(diarias)
                    end@ return
                }
            """.trimIndent()

            val result = JumpSpacing.violations(source)

            result shouldBeEqualTo listOf(3, 8)
        }

        @Test
        fun `Deve ignorar o salto quando ele está no meio da linha, em ramo de when ou depois de elvis`() {
            val source = """
                fun parse(value: String?): Int {
                    val text = value
                        ?: return 0
                    val size = text.length; if (size > 9) println(size) else return size
                    text.forEach { return 1 }
                    when (size) {
                        0 -> println(size)
                        1 ->
                            return 1
                        else -> println(size)
                    }
                    val half = if (size > 1) size else return 2
                    println(half); return half
                }
            """.trimIndent()

            val result = JumpSpacing.violations(source)

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve medir a linha de baixo a partir do fim da instrução quando o salto ocupa várias linhas`() {
            val source = """
                fun search(values: List<Int>) {
                    for (value in values) {

                        if (value > 3 &&
                            value < 9
                        ) break
                        println(value)
                    }

                    return println(
                        values,
                    )
                }
            """.trimIndent()

            val result = JumpSpacing.violations(source)

            result shouldBeEqualTo listOf(4)
        }

        @Test
        fun `Deve apontar o salto quando há comentário em linha própria entre ele e o fechamento do bloco`() {
            val source = """
                fun total(diarias: Int): Int {
                    println(diarias)

                    return diarias
                    // nunca chega aqui
                }

                fun skip(diarias: Int) {
                    if (diarias > 0) return

                    /* nunca chega aqui */
                }
            """.trimIndent()

            val result = JumpSpacing.violations(source)

            result shouldBeEqualTo listOf(4, 9)
        }

        @Test
        fun `Deve ignorar o salto quando ele está em texto ou comentário`() {
            val source = "fun describe() {\n" +
                "    val text = \"\"\"\n" +
                "        a\n" +
                "        return\n" +
                "        b\n" +
                "    \"\"\"\n" +
                "    // return\n" +
                "    /*\n" +
                "    throw\n" +
                "    */\n" +
                "    println(text)\n" +
                "}\n"

            val result = JumpSpacing.violations(source)

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar o salto quando há linha em branco acima do comentário colado e outro comentário no fim da linha do salto`() {
            val source = """
                fun total(diarias: Int): Int {
                    println(diarias)

                    // sem taxa de limpeza
                    return diarias // em reais
                }
            """.trimIndent()

            val result = JumpSpacing.violations(source)

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar todo o Kotlin do repositório quando lê os arquivos versionados e novos`() {
            // O Gradle roda o teste na pasta do módulo
            val root = File("").absoluteFile.parentFile
            val files = kotlinFiles(root)

            val result = files.flatMap { file ->
                JumpSpacing.violations(file.readText()).map { "${file.toRelativeString(root)}:$it" }
            }

            files.shouldNotBeEmpty()
            result.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("fix")
    inner class FixTests {
        @Test
        fun `Deve inserir a linha em branco acima do comentário quando há comentário colado ao salto`() {
            val source = """
                fun total(diarias: Int): Int {
                    println(diarias) // em reais
                    // sem taxa de limpeza
                    return diarias
                }
            """.trimIndent()

            val result = JumpSpacing.fix(source)

            result shouldBeEqualTo """
                fun total(diarias: Int): Int {
                    println(diarias) // em reais

                    // sem taxa de limpeza
                    return diarias
                }
            """.trimIndent()
        }

        @Test
        fun `Deve manter o comentário no lugar quando ele está entre o salto e o fechamento do bloco`() {
            val source = """
                fun total(diarias: Int): Int {
                    println(diarias)
                    return diarias
                    // nunca chega aqui
                }
            """.trimIndent()

            val result = JumpSpacing.fix(source)

            result shouldBeEqualTo """
                fun total(diarias: Int): Int {
                    println(diarias)

                    return diarias
                    // nunca chega aqui
                }
            """.trimIndent()
            JumpSpacing.violations(result) shouldBeEqualTo listOf(4)
        }

        @Test
        fun `Deve manter o else colado ao salto quando o salto é o ramo sem chaves`() {
            val source = """
                fun total(diarias: Int): Int {
                    if (diarias > 0)
                        return diarias
                    else
                        println(diarias)
                    println(diarias)
                }
            """.trimIndent()

            val result = JumpSpacing.fix(source)

            result shouldBeEqualTo """
                fun total(diarias: Int): Int {
                    if (diarias > 0)
                        return diarias
                    else
                        println(diarias)

                    println(diarias)
                }
            """.trimIndent()
        }

        @Test
        fun `Deve corrigir sem violação restante e sem mudar nada numa segunda passada quando os saltos estão colados`() {
            val source = """
                fun search(values: List<Int>): Int {
                    for (value in values) {
                        println(value)
                        if (value < 0) continue
                        // acima do limite
                        if (value > 9) break
                        println(value)
                    }
                    return values.size
                }
            """.trimIndent()

            val result = JumpSpacing.fix(source)

            result shouldBeEqualTo """
                fun search(values: List<Int>): Int {
                    for (value in values) {
                        println(value)

                        if (value < 0) continue

                        // acima do limite
                        if (value > 9) break

                        println(value)
                    }

                    return values.size
                }
            """.trimIndent()
            JumpSpacing.violations(result).shouldBeEmpty()
            JumpSpacing.fix(result) shouldBeEqualTo result
        }
    }

    private fun kotlinFiles(root: File): List<File> {
        // Com `-z` o git não escapa o caminho com acento
        val command = listOf(
            "git", "ls-files", "-z", "--cached", "--others", "--exclude-standard", "--", "*.kt",
        )
        val process = ProcessBuilder(command)
            .directory(root)
            .apply { environment().keys.removeIf { it.startsWith(prefix = "GIT_") } }
            .redirectError(ProcessBuilder.Redirect.INHERIT)
            .start()
        val output = process.inputStream.bufferedReader().readText()

        process.waitFor() shouldBeEqualTo 0

        // O apagado sem stage segue no índice
        return output.split('\u0000')
            .filter { it.isNotEmpty() }
            .map { File(root, it) }
            .filter { it.isFile }
    }
}
