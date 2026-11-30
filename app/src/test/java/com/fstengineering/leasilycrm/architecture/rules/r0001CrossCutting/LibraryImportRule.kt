package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object LibraryImportRule {
    private const val WORK = "androidx.work"
    private const val KOIN = "org.koin"
    private const val FIREBASE = "com.google.firebase"
    private val libraries = listOf(
        "android.security",
        "javax.crypto",
        "java.security",
        "io.ktor",
        "androidx.datastore",
        "androidx.credentials",
        "com.google.android.libraries.identity",
        "androidx.room",
        WORK,
        KOIN,
        FIREBASE,
    )
    private val rootLibraries = setOf(WORK, KOIN)
    private val usage = Regex(
        """\b(${libraries.joinToString("|") { Regex.escape(it) }})\.(?:[\w.]*\w|\*)""",
    )

    /**
     * Avalia o uso de biblioteca externa na produção, por import ou nome qualificado:
     *
     * - `android.security`, `javax.crypto`, `java.security`, `io.ktor`, `androidx.datastore`,
     *   `androidx.credentials`, `com.google.android.libraries.identity` e `androidx.room` devem
     *   ficar em `infra/` e `di/`;
     * - `androidx.work` e `org.koin` devem ficar em `infra/`, `di/` ou no pacote raiz;
     * - `com.google.firebase` deve ficar só em `core/infra/adapters`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { file ->
            usage.findAll(ExecutableCode.of(file.text))
                .filterNot { isAllowed(file, library = it.groupValues[1]) }
                .map { it.value }
                .distinct()
                .map {
                    "${file.nameWithExtension}: a biblioteca externa fica atrás da infra, sem `$it`"
                }
                .toList()
        }
        .sorted()

    private fun isAllowed(file: KoFileDeclaration, library: String): Boolean {
        val segments = ProductionSources.segmentsBelowRoot(file)
        if (library == FIREBASE) return segments.take(3) == listOf("core", "infra", "adapters")

        val isRoot = library in rootLibraries && segments.isEmpty()

        return isRoot || segments.any { it == "infra" || it == "di" }
    }
}
