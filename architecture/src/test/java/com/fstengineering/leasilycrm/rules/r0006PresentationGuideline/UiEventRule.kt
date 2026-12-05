package com.fstengineering.leasilycrm.rules.r0006PresentationGuideline

import com.fstengineering.leasilycrm.sources.ProductionSources
import com.fstengineering.leasilycrm.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoInterfaceDeclaration
import com.lemonappdev.konsist.api.declaration.KoObjectDeclaration
import com.lemonappdev.konsist.api.provider.KoContainingDeclarationProvider
import com.lemonappdev.konsist.api.provider.KoNameProvider

object UiEventRule {
    private const val EVENT = "UiEvent"
    private const val KERNEL_PACKAGE = "com.fstengineering.leasilycrm.core.presentation.models"

    private val verbs = listOf(
        "Show", "Close", "Finish", "Navigate", "Request",
        "Scroll", "Register", "Validate", "Exit", "Edit",
    )

    // O verbo é a primeira palavra inteira do nome: `Showcase` não começa por `Show`
    private val verbName = Regex("""(?:${verbs.joinToString("|")})(?![a-z])\w*""")
    private val eventName = Regex("""\w*UiEvents?""")
    private val channelType = Regex("""\bChannel\b\s*(?=[<(])""")
    private val bufferedArguments =
        Regex("""^\(\s*(?:capacity\s*=\s*)?Channel\.BUFFERED\s*,?\s*\)""")
    private val sharedFlow = Regex("""\bMutableSharedFlow\b""")
    private val scopeLaunch = Regex("""\blaunchIn\b""")
    private val published = Regex("""\breceiveAsFlow\b""")
    private val lifecycleCall = Regex("""(?<!>)\.\s*collectWithLifecycle\s*\(""")
    private val eventsCollection =
        Regex("""([\w.]+)\s*\.\s*uiEvents\s*\.\s*collectWithLifecycle\s*\(""")
    private val effectCall = Regex("""\bLaunchedEffect\s*\(""")
    private val namedArgument = Regex("""^lifecycle\s*=\s*""")
    private val initCall = Regex("""\binit\s*\(""")
    private val suspendingSend = Regex("""\.\s*send\s*\(""")
    private val anyCollector = Regex("""\.\s*collect\b""")
    private val eventCollectLatest = Regex(
        """(?:Events|scrollToFieldFlow|receiveAsFlow\s*\(\s*\))\s*\.\s*collectLatest\b""",
    )
    private val eventsRead =
        Regex("""(?<!\bval )\buiEvents\b(?!\s*\.\s*collectWithLifecycle\b)""")

    /**
     * Avalia o evento de tela na produção. Em toda a produção:
     *
     * - todo canal deve ser `Channel(Channel.BUFFERED)`, sem outro argumento;
     * - `uiEvents` deve ser lido só por `collectWithLifecycle`;
     * - `collectWithLifecycle` deve receber só o ciclo de vida;
     * - a coleta de `uiEvents` deve ficar num `LaunchedEffect` com a tela e o ciclo de vida como
     *   chaves, sem `init()`;
     * - o fluxo de nome terminado em `Events`, o `scrollToFieldFlow` e o `receiveAsFlow()` não
     *   devem usar `collectLatest`;
     * - o evento deve ser `sealed interface UiEvent` aninhado na tela (ou o do `core`);
     * - o subtipo de `UiEvent` deve ser declarado no corpo da interface;
     * - o membro do `UiEvent` deve começar por um verbo do conjunto.
     *
     * Só nos arquivos de ViewModel:
     *
     * - a tela deve emitir com `trySend`, sem `send`;
     * - a tela não deve usar `MutableSharedFlow` nem `launchIn`;
     * - a tela deve publicar o fluxo do canal só como `uiEvents`;
     * - a tela deve coletar com `collectLatest`, salvo fluxo de nome terminado em `Events`;
     * - a classe deve terminar em `UiEvent` e, depois dele, só no `companion object`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { file ->
            val screen = if (ProductionSources.isViewModel(file)) {
                screenFlowViolations(file) + stateCollectViolations(file) + orderViolations(file)
            } else {
                emptyList()
            }
            screen + channelViolations(file) + collectionViolations(file) +
                lifecycleViolations(file) + effectViolations(file) + declarationViolations(file) +
                memberViolations(file) + verbViolations(file)
        }
        .sorted()

    private fun channelViolations(file: KoFileDeclaration) = listOfNotNull(
        "${file.nameWithExtension}: o canal deve ser `Channel(Channel.BUFFERED)`"
            .takeIf { hasUnbufferedChannel(TestSources.code(file)) },
    )

    private fun hasUnbufferedChannel(code: String) = channelType.findAll(code).any {
        val call = skipTypeArguments(code.substring(it.range.last + 1))
        call.startsWith("(") && !bufferedArguments.containsMatchIn(call)
    }

    private fun skipTypeArguments(text: String): String {
        // Devolve o que vem depois do `<…>` inicial, em qualquer profundidade; o `>` de `->`
        // não fecha
        if (!text.startsWith("<")) return text

        var depth = 0
        for ((index, char) in text.withIndex()) {
            if (char == '<') depth++
            if (char == '>' && text[index - 1] != '-' && --depth == 0) {
                return text.substring(index + 1).trimStart()
            }
        }

        return ""
    }

    private fun screenFlowViolations(file: KoFileDeclaration): List<String> {
        val code = TestSources.code(file)
        val name = file.nameWithExtension
        val apis = listOfNotNull(
            "$name: a tela não deve usar `send`; emita com `trySend`"
                .takeIf { suspendingSend.containsMatchIn(code) },
            "$name: a tela não deve usar `MutableSharedFlow`; emita evento por `Channel`"
                .takeIf { sharedFlow.containsMatchIn(code) },
            "$name: a tela não deve usar `launchIn`; colete com `collectLatest`"
                .takeIf { scopeLaunch.containsMatchIn(code) },
        )
        val renamed = ProductionSources.viewModels(file)
            .flatMap { it.properties(includeNested = false) }
            .filter { !it.hasPrivateModifier && it.name != "uiEvents" }
            .filter { published.containsMatchIn(TestSources.code(it.text)) }
            .map { "$name: o fluxo de eventos `${it.name}` deve se chamar `uiEvents`" }

        return apis + renamed
    }

    private fun lifecycleViolations(file: KoFileDeclaration): List<String> {
        val code = TestSources.code(file)
        val passesMore = lifecycleCall.findAll(code)
            .any { hasSecondArgument(code.substring(it.range.last + 1)) }

        if (!passesMore) return emptyList()

        return listOf(
            "${file.nameWithExtension}: `collectWithLifecycle` deve receber só o ciclo de vida; " +
                "o estado mínimo é `STARTED`",
        )
    }

    private fun effectViolations(file: KoFileDeclaration): List<String> {
        val code = TestSources.code(file)
        val effects = effectCall.findAll(code).mapNotNull { effectAt(code, it.range.last) }.toList()

        return eventsCollection.findAll(code)
            .mapNotNull { collection ->
                val screen = collection.groupValues[1]
                val lifecycle = arguments(code, collection.range.last).first.firstOrNull()
                    ?.replaceFirst(namedArgument, "")
                    ?: return@mapNotNull null
                val isOwnEffect = effects.any {
                    collection.range.first in it.body &&
                        it.keys == listOf(screen, lifecycle) &&
                        !initCall.containsMatchIn(code.substring(it.body))
                }

                if (isOwnEffect) return@mapNotNull null

                "${file.nameWithExtension}: a coleta de `$screen.uiEvents` deve ficar num " +
                    "`LaunchedEffect($screen, $lifecycle)` sem `init()`"
            }
            .distinct()
            .toList()
    }

    private class Effect(val keys: List<String>, val body: IntRange)

    private fun effectAt(code: String, open: Int): Effect? {
        val (keys, close) = arguments(code, open)
        val start = code.indexOf('{', close)

        if (start < 0 || code.substring(close + 1, start).isNotBlank()) return null

        var depth = 0
        for (index in start..code.lastIndex) {
            if (code[index] == '{') depth++

            if (code[index] == '}' && --depth == 0) return Effect(keys, start..index)
        }

        return null
    }

    private fun arguments(code: String, open: Int): Pair<List<String>, Int> {
        // Devolve os argumentos da chamada aberta em `open` e a posição do parêntese que a fecha
        val found = mutableListOf<String>()
        var depth = 0
        var start = open + 1
        for (index in open + 1..code.lastIndex) {
            val char = code[index]
            val isClose = char in ")]}" && depth == 0
            if (isClose || (char == ',' && depth == 0)) {
                found += code.substring(start, index).trim()
                start = index + 1
            }

            if (isClose) return found.filter { it.isNotEmpty() } to index

            if (char in "([{") depth++
            if (char in ")]}") depth--
        }

        return found to code.lastIndex
    }

    private fun hasSecondArgument(arguments: String): Boolean {
        // Procura vírgula no nível da chamada seguida de algo além do fecha-parêntese
        var depth = 0
        for ((index, char) in arguments.withIndex()) {
            when {
                char in "([{" -> depth++
                char in ")]}" && depth == 0 -> return false
                char in ")]}" -> depth--
                char == ',' && depth == 0 ->
                    return !arguments.substring(index + 1).trimStart().startsWith(")")
            }
        }

        return false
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
        val screen = container as? KoClassDeclaration ?: return false

        return ProductionSources.isViewModelClass(screen)
    }

    private fun isKernelEvent(file: KoFileDeclaration, declaration: Any): Boolean {
        if (!isSealedEvent(declaration) || file.packagee?.name != KERNEL_PACKAGE) return false

        val container = (declaration as KoContainingDeclarationProvider).containingDeclaration

        return container is KoFileDeclaration
    }

    private fun isSealedEvent(declaration: Any) = declaration is KoInterfaceDeclaration &&
        declaration.name == EVENT && declaration.hasSealedModifier

    private fun memberViolations(file: KoFileDeclaration): List<String> {
        // Todo subtipo de um `UiEvent` deve estar no corpo da interface
        val subtypes = file.classes(includeNested = true)
            .filter { subtype -> subtype.parents().any { isEventName(it.name) } }
            .map { it.name to it.containingDeclaration } +
            file.objects(includeNested = true)
                .filter { subtype -> subtype.parents().any { isEventName(it.name) } }
                .map { it.name to it.containingDeclaration }

        return subtypes
            .filterNot { (_, container) -> (container as? KoInterfaceDeclaration)?.name == EVENT }
            .map { (name, _) ->
                "${file.nameWithExtension}: o evento `$name` deve ser declarado dentro do " +
                    "`UiEvent`"
            }
    }

    private fun isEventName(parent: String) = parent.substringAfterLast('.') == EVENT

    private fun verbViolations(file: KoFileDeclaration) = file.interfaces(includeNested = true)
        .filter { it.name == EVENT }
        .flatMap { it.declarations(includeNested = false, includeLocal = false) }
        .filter {
            it is KoClassDeclaration || it is KoInterfaceDeclaration || it is KoObjectDeclaration
        }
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
