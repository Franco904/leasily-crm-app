package com.fstengineering.leasilycrm.blocks

import com.fstengineering.leasilycrm.testUtils.repositoryViolations
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BlockSizeTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve apontar a quarta instrução quando há quatro instruções de uma linha seguidas na função`() {
            val source = """
                fun charge(diaria: Int, noites: Int) {
                    val estadia = diaria * noites
                    val limpeza = 90
                    val total = estadia + limpeza
                    println(total)
                }
            """.trimIndent()

            val result = BlockSize.violations(source)

            result shouldBeEqualTo listOf(5)
        }

        @Test
        fun `Deve aceitar o corpo quando há linha em branco entre blocos de até três instruções`() {
            val source = """
                fun charge(diaria: Int, noites: Int) {
                    val estadia = diaria * noites
                    val limpeza = 90
                    val total = estadia + limpeza

                    println(total)
                    println(limpeza)
                    println(estadia)

                    // em reais
                    println(diaria)
                }
            """.trimIndent()

            val result = BlockSize.violations(source)

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve apontar as linhas em ordem quando o bloco depois da linha em branco passa do limite, antes de uma função local longa`() {
            val source = """
                fun print() {
                    println(0)

                    println(1)
                    println(2)
                    println(3)
                    println(4)

                    fun printDiaria() {
                        println(1)
                        println(2)
                        println(3)
                        println(4)
                    }
                }
            """.trimIndent()

            val result = BlockSize.violations(source)

            result shouldBeEqualTo listOf(7, 13)
        }

        @Test
        fun `Deve manter a contagem quando há comentário ou documentação entre as instruções`() {
            val source = """
                fun charge(diaria: Int, noites: Int) {
                    val estadia = diaria * noites // em reais
                    // taxa fixa
                    val limpeza = 90
                    /*
                     * Somatório
                     */
                    val total = estadia + limpeza
                    /** Recibo do Hóspede. */
                    val recibo = "Total: " + total
                }
            """.trimIndent()

            val result = BlockSize.violations(source)

            result shouldBeEqualTo listOf(10)
        }

        @Test
        fun `Deve manter a contagem quando o comentário no fim da linha continua na linha de baixo`() {
            val source = """
                fun charge() {
                    val estadia = 1
                    val limpeza = 2
                    val total = 3
                    val recibo = 4 /* em
                    reais */
                }
            """.trimIndent()

            val result = BlockSize.violations(source)

            result shouldBeEqualTo listOf(5)
        }

        @Test
        fun `Deve aceitar o corpo quando a linha em branco fica entre a documentação e a declaração`() {
            val source = """
                fun charge() {
                    println(1)
                    println(2)
                    println(3)
                    /** Recibo do Hóspede. */

                    val recibo = 4
                }
            """.trimIndent()

            val result = BlockSize.violations(source)

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve recomeçar a contagem quando há instrução de várias linhas`() {
            val source = """
                fun charge(diaria: Int, noites: Int) {
                    val estadia = diaria * noites
                    val limpeza = 90
                    val total = sum(
                        estadia,
                        limpeza,
                    )
                    println(total)
                    println(limpeza)
                    println(estadia)
                    @Marker
                    val recibo = total
                    println(recibo)
                }
            """.trimIndent()

            val result = BlockSize.violations(source)

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve apontar a sequência quando ela está em lambda, condicional, laço, inicializador, leitor de propriedade ou função local`() {
            val source = """
                val module = factory {
                    println(1)
                    println(2)
                    println(3)
                    println(4)
                }

                class Recibo {
                    init {
                        println(1)
                        println(2)
                        println(3)
                        println(4)
                    }

                    val total: Int
                        get() {
                            println(1)
                            println(2)
                            println(3)
                            return 4
                        }

                    fun print(diarias: List<Int>) {
                        if (diarias.isEmpty()) {
                            println(1)
                            println(2)
                            println(3)
                            println(4)
                        }

                        for (diaria in diarias) {
                            println(1)
                            println(2)
                            println(3)
                            println(4)
                        }

                        fun printDiaria() {
                            println(1)
                            println(2)
                            println(3)
                            println(4)
                        }
                    }
                }
            """.trimIndent()

            val result = BlockSize.violations(source)

            result shouldBeEqualTo listOf(5, 13, 21, 29, 36, 43)
        }

        @Test
        fun `Deve ignorar a sequência quando ela é de declarações, de ramos de seleção ou de argumentos`() {
            val source = """
                const val A = 1
                const val B = 2
                const val C = 3
                const val D = 4

                class Recibo {
                    val a = 1
                    val b = 2
                    val c = 3
                    val d = 4

                    companion object {
                        const val A = 1
                        const val B = 2
                        const val C = 3
                        const val D = 4
                    }
                }

                object Taxas {
                    val a = 1
                    val b = 2
                    val c = 3
                    val d = 4
                }

                fun label(diarias: Int) {
                    val text = when (diarias) {
                        1 -> "a"
                        2 -> "b"
                        3 -> "c"
                        else -> "d"
                    }

                    println(
                        listOf(
                            diarias,
                            diarias,
                            diarias,
                            diarias,
                        ),
                    )
                }
            """.trimIndent()

            val result = BlockSize.violations(source)

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve apontar a sequência uma só vez quando ela passa muito do limite`() {
            val source = """
                fun print() {
                    println(1)
                    println(2)
                    println(3)
                    println(4)
                    println(5)
                    println(6)
                    println(7)
                    println(8)
                }
            """.trimIndent()

            val result = BlockSize.violations(source)

            result shouldBeEqualTo listOf(5)
        }

        @Test
        fun `Deve contar cada instrução quando várias dividem a linha`() {
            val source = """
                fun print() {
                    println(1); println(2)
                    println(3); println(4)
                }
            """.trimIndent()

            val result = BlockSize.violations(source)

            result shouldBeEqualTo listOf(3)
        }

        @Test
        fun `Deve ignorar a sequência quando ela é o corpo direto de um apply`() {
            val source = """
                fun createIntent() {
                    Intent().apply {
                        action = "a"
                        type = "b"
                        flags = 1
                        data = "c"
                    }

                    Intent().apply {
                        run {
                            println(1)
                            println(2)
                            println(3)
                            println(4)
                        }
                    }
                }
            """.trimIndent()

            val result = BlockSize.violations(source)

            result shouldBeEqualTo listOf(14)
        }

        @Test
        fun `Deve aceitar todo o Kotlin do repositório quando lê os arquivos versionados e novos`() {
            val result = repositoryViolations(BlockSize::violations)

            result shouldBeEqualTo emptyList()
        }
    }
}
