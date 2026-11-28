package com.fstengineering.leasilycrm.architecture.rules

import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoInterfaceDeclaration
import com.lemonappdev.konsist.api.provider.KoContainingDeclarationProvider
import com.lemonappdev.konsist.api.provider.KoNameProvider

object UiEventRule {
    private const val EVENT = "UiEvent"
    private const val KERNEL_PACKAGE = "com.fstengineering.leasilycrm.core.presentation.models"

    private val verbs = listOf(
        "Show", "Close", "Finish", "Navigate", "Request",
        "Scroll", "Register", "Validate", "Exit", "Edit",
    )

    /** O verbo é a primeira palavra inteira do nome: `Showcase` não começa por `Show`. */
    private val verbName = Regex("""(?:${verbs.joinToString("|")})(?![a-z])\w*""")
    private val eventName = Regex("""\w*UiEvents?""")
    private val unbufferedChannel = Regex(
        """\bChannel\s*(?:<[^()=]*>)?\s*\((?!\s*(?:capacity\s*=\s*)?Channel\.BUFFERED\b)""",
    )
    private val suspendingSend = Regex("""\.\s*send\s*\(""")
    private val anyCollector = Regex("""\.\s*collect\b""")
    private val eventCollectLatest = Regex(
        """(?:Events|scrollToFieldFlow|receiveAsFlow\s*\(\s*\))\s*\.\s*collectLatest\b""",
    )
    private val eventsRead =
        Regex("""(?<!\bval )\buiEvents\b(?!\s*\.\s*collectWithLifecycle\b)""")

    /**
     * O canal da tela deve ser `Channel(Channel.BUFFERED)`, emitido com `trySend`. A tela deve
     * coletar com `collectLatest`, salvo fluxo de nome terminado em `Events`, que não deve usar
     * `collectLatest` (nem `scrollToFieldFlow`). `uiEvents` deve ser lido só por
     * `collectWithLifecycle`. O evento deve ser `sealed interface UiEvent` aninhado na tela (ou o
     * do `core`), com membros iniciados por um verbo do conjunto, e fechar a classe antes só do
     * `companion object`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { file ->
            val screen = if (ProductionSources.isViewModel(file)) {
                channelViolations(file) + stateCollectViolations(file) + orderViolations(file)
            } else {
                emptyList()
            }
            screen + collectionViolations(file) + declarationViolations(file) + verbViolations(file)
        }
        .sorted()

    private fun channelViolations(file: KoFileDeclaration): List<String> {
        val code = TestSources.code(file)
        val channel = "${file.nameWithExtension}: o canal da tela deve ser " +
            "`Channel(Channel.BUFFERED)`"
        val send = "${file.nameWithExtension}: a tela não deve usar `send`; emita com `trySend`"

        return listOfNotNull(
            channel.takeIf { unbufferedChannel.containsMatchIn(code) },
            send.takeIf { suspendingSend.containsMatchIn(code) },
        )
    }

    private fun stateCollectViolations(file: KoFileDeclaration): List<String> {
        val code = TestSources.code(file)
        val collectsState = anyCollector.findAll(code)
            .any { !code.substring(0, it.range.first).trimEnd().endsWith("Events") }
        if (!collectsState) return emptyList()

        return listOf(
            "${file.nameWithExtension}: a tela deve coletar estado com `collectLatest`; " +
                "`collect` é só para fluxo de eventos",
        )
    }

    private fun collectionViolations(file: KoFileDeclaration): List<String> {
        val code = TestSources.code(file)
        val read = "${file.nameWithExtension}: `uiEvents` deve ser lido só por " +
            "`uiEvents.collectWithLifecycle`"
        val dropped = "${file.nameWithExtension}: o fluxo de eventos não deve usar " +
            "`collectLatest`, que descarta eventos; use `collect`"

        return listOfNotNull(
            read.takeIf { eventsRead.containsMatchIn(code) },
            dropped.takeIf { eventCollectLatest.containsMatchIn(code) },
        )
    }

    private fun declarationViolations(file: KoFileDeclaration): List<String> {
        val declarations = file.classes(includeNested = true) +
            file.interfaces(includeNested = true) +
            file.objects(includeNested = true)
        val isMisplaced = declarations
            .filter { eventName.matches((it as KoNameProvider).name) }
            .any { !isScreenEvent(it) && !isKernelEvent(file, it) }
        if (!isMisplaced) return emptyList()

        return listOf(
            "${file.nameWithExtension}: o evento deve ser `sealed interface UiEvent` aninhado " +
                "na tela (ou o do `core`)",
        )
    }

    private fun isScreenEvent(declaration: Any): Boolean {
        if (!isSealedEvent(declaration)) return false
        val container = (declaration as KoContainingDeclarationProvider).containingDeclaration
        return (container as? KoClassDeclaration)?.hasParentWithName("ViewModel") == true
    }

    private fun isKernelEvent(file: KoFileDeclaration, declaration: Any): Boolean {
        if (!isSealedEvent(declaration) || file.packagee?.name != KERNEL_PACKAGE) return false
        val container = (declaration as KoContainingDeclarationProvider).containingDeclaration
        return container is KoFileDeclaration
    }

    private fun isSealedEvent(declaration: Any) = declaration is KoInterfaceDeclaration &&
        declaration.name == EVENT && declaration.hasSealedModifier

    private fun verbViolations(file: KoFileDeclaration) = file.interfaces(includeNested = true)
        .filter { it.name == EVENT }
        .flatMap { it.declarations(includeNested = false, includeLocal = false) }
        .filterIsInstance<KoNameProvider>()
        .filterNot { verbName.matches(it.name) }
        .map {
            "${file.nameWithExtension}: o evento `${it.name}` deve começar por " +
                "${verbs.dropLast(1).joinToString()} ou ${verbs.last()}"
        }

    private fun orderViolations(file: KoFileDeclaration): List<String> {
        val isOutOfOrder = ProductionSources.viewModels(file).any { screen ->
            val names = screen.declarations(includeNested = false, includeLocal = false)
                .filterIsInstance<KoNameProvider>()
                .map { it.name }
            val companion = screen.objects(includeNested = false)
                .firstOrNull { it.hasCompanionModifier }
                ?.name
            val beforeCompanion = if (names.lastOrNull() == companion) names.dropLast(1) else names

            val isCompanionLast = companion == null || names.last() == companion
            val isEventLast = EVENT !in beforeCompanion || beforeCompanion.last() == EVENT
            !isCompanionLast || !isEventLast
        }
        if (!isOutOfOrder) return emptyList()

        return listOf(
            "${file.nameWithExtension}: a tela deve terminar em `UiEvent` e, depois dele, só no " +
                "`companion object`",
        )
    }
}
