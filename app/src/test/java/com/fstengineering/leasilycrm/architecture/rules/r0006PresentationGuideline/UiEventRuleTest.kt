package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class UiEventRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o canal e o envio quando o evento pode travar a tela`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    private val _a = Channel<UiEvent>()\n" +
                    "    private val _b = Channel<UiEvent>(Channel.RENDEZVOUS)\n" +
                    "    fun init() { launch { _a.send(UiEvent.ShowA) } }\n" +
                    "}\n",
            )

            val result = UiEventRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "FooViewModel.kt: a tela não deve usar `send`; emita com `trySend`",
                unbuffered("FooViewModel.kt"),
            )
        }

        @Test
        fun `Deve aceitar o canal quando ele tem buffer e o evento é emitido sem suspender`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    private val _uiEvents = Channel<UiEvent>(Channel.BUFFERED)\n" +
                    "    val uiEvents = _uiEvents.receiveAsFlow()\n" +
                    "    fun init() {\n" +
                    "        watch().collectLatest { _uiEvents.trySend(UiEvent.ShowA) }\n" +
                    "        LaunchedEffect(parent, lifecycle) {\n" +
                    "            parent.uiEvents.collectWithLifecycle(lifecycle) { }\n" +
                    "        }\n" +
                    "        parentEvents\n" +
                    "            .collect { }\n" +
                    "    }\n" +
                    "    sealed interface UiEvent {\n" +
                    "        data object ShowA : UiEvent\n" +
                    "        data class RequestB(val a: Int) : UiEvent\n" +
                    "    }\n" +
                    "    private companion object { const val A = 1 }\n" +
                    "}\n",
            )

            val result = UiEventRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar a coleta quando ela pode descartar evento ou ignora o ciclo de vida`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooScreen",
                "fun a() {\n" +
                    "    viewModel.uiEvents.collect { }\n" +
                    "    parent\n" +
                    "        .uiEvents\n" +
                    "        .collectLatest { }\n" +
                    "    scrollToFieldFlow.collectLatest { }\n" +
                    "    handle(viewModel.uiEvents)\n" +
                    "}\n",
            )

            val result = UiEventRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "FooScreen.kt: `uiEvents` deve ser lido só por `uiEvents.collectWithLifecycle`",
                "FooScreen.kt: o fluxo de eventos não deve usar `collectLatest`, que descarta eventos; use `collect`",
            )
        }

        @Test
        fun `Deve reportar a coleta de estado quando a tela não descarta o valor antigo`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    fun init() {\n" +
                    "        watch(a(1))\n" +
                    "            .collect { }\n" +
                    "    }\n" +
                    "}\n",
            )

            val result = UiEventRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "FooViewModel.kt: a tela deve coletar estado com `collectLatest`; `collect` é só para fluxo de eventos",
            )
        }

        @Test
        fun `Deve reportar o evento quando ele não é uma interface selada dentro da tela`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "Loose",
                "class UiEvent\n",
            )
            plant(
                dir,
                "foo.presentation",
                "Plural",
                "sealed interface UiEvents\n",
            )
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    interface UiEvent\n" +
                    "}\n",
            )

            plant(
                dir,
                "foo.presentation",
                "Detached",
                "sealed interface UiEvent\n" +
                    "class Holder { sealed interface UiEvent }\n",
            )

            val result = UiEventRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("Detached.kt", "FooViewModel.kt", "Loose.kt", "Plural.kt").map {
                "$it: o evento deve ser `sealed interface UiEvent` aninhado na tela (ou o do `core`)"
            }
        }

        @Test
        fun `Deve reportar o membro do evento quando o nome não começa por um verbo do conjunto`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    sealed interface UiEvent {\n" +
                    "        data object Snackbar : UiEvent\n" +
                    "        data class ShowA(val a: Int) : UiEvent\n" +
                    "    }\n" +
                    "}\n",
            )
            plant(
                dir,
                "core.presentation.models",
                "UiEvent",
                "sealed interface UiEvent {\n" +
                    "    data object Showcase : UiEvent\n" +
                    "    data object BottomSheet : UiEvent\n" +
                    "}\n",
            )

            val result = UiEventRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                verb("FooViewModel.kt", "Snackbar"),
                verb("UiEvent.kt", "BottomSheet"),
                verb("UiEvent.kt", "Showcase"),
            )
        }

        @Test
        fun `Deve reportar a ordem quando o evento ou o objeto companheiro não fecham a tela`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    sealed interface UiEvent\n" +
                    "    fun init() { }\n" +
                    "}\n",
            )
            plant(
                dir,
                "foo.presentation",
                "BarViewModel",
                "class BarViewModel : ViewModel() {\n" +
                    "    private companion object { }\n" +
                    "    sealed interface UiEvent\n" +
                    "}\n",
            )

            val result = UiEventRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("BarViewModel.kt", "FooViewModel.kt").map {
                "$it: a tela deve terminar em `UiEvent` e, depois dele, só no `companion object`"
            }
        }

        @Test
        fun `Deve reportar o canal quando ele está sem buffer em qualquer arquivo ou descarta evento`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooScreen",
                "val a = Channel<Int>()\n",
            )
            plant(
                dir,
                "foo.presentation",
                "BarScreen",
                "val b = Channel<() -> Unit>()\n",
            )
            plant(
                dir,
                "foo.presentation",
                "BazScreen",
                "val c = Channel<Map<Int, List<Int>>>(Channel.BUFFERED, BufferOverflow.DROP_OLDEST)\n",
            )

            val result = UiEventRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("BarScreen.kt", "BazScreen.kt", "FooScreen.kt").map { unbuffered(it) }
        }

        @Test
        fun `Deve aceitar o canal quando ele só declara o buffer`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooScreen",
                "val a = Channel<() -> Unit>(Channel.BUFFERED)\n" +
                    "val b = Channel<Int>(\n" +
                    "    capacity = Channel.BUFFERED,\n" +
                    ")\n" +
                    "val c: ReceiveChannel<Int> = open()\n",
            )

            val result = UiEventRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar a tela quando ela publica evento por outro fluxo ou outro nome`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    private val _a = MutableSharedFlow<Int>()\n" +
                    "    val events = _channel.receiveAsFlow()\n" +
                    "    fun init() {\n" +
                    "        watch().onEach { }.launchIn(viewModelScope)\n" +
                    "    }\n" +
                    "}\n",
            )

            val result = UiEventRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "FooViewModel.kt: a tela não deve usar `MutableSharedFlow`; emita evento por `Channel`",
                "FooViewModel.kt: a tela não deve usar `launchIn`; colete com `collectLatest`",
                "FooViewModel.kt: o fluxo de eventos `events` deve se chamar `uiEvents`",
            )
        }

        @Test
        fun `Deve reportar a coleta quando ela troca o estado mínimo do ciclo de vida`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooScreen",
                "fun a() {\n" +
                    "    LaunchedEffect(viewModel, lifecycle) {\n" +
                    "        viewModel.uiEvents.collectWithLifecycle(lifecycle, Lifecycle.State.CREATED) { }\n" +
                    "    }\n" +
                    "}\n",
            )

            val result = UiEventRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "FooScreen.kt: `collectWithLifecycle` deve receber só o ciclo de vida; o estado mínimo é `STARTED`",
            )
        }

        @Test
        fun `Deve aceitar a coleta quando ela recebe só o ciclo de vida`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooScreen",
                "fun <T> Flow<T>.collectWithLifecycle(\n" +
                    "    lifecycle: Lifecycle,\n" +
                    "    minActiveState: Lifecycle.State = Lifecycle.State.STARTED,\n" +
                    ") { }\n" +
                    "fun a() {\n" +
                    "    LaunchedEffect(viewModel, owner(a, b).lifecycle,) {\n" +
                    "        viewModel.uiEvents.collectWithLifecycle(owner(a, b).lifecycle,) { x, y -> }\n" +
                    "    }\n" +
                    "}\n",
            )

            val result = UiEventRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar a coleta quando o efeito dela não é só dela`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "UnitKey",
                "fun a() {\n" +
                    "    LaunchedEffect(Unit) {\n" +
                    "        viewModel.uiEvents.collectWithLifecycle(lifecycle) { }\n" +
                    "    }\n" +
                    "}\n",
            )
            plant(
                dir,
                "foo.presentation",
                "OtherScreenKey",
                "fun a() {\n" +
                    "    LaunchedEffect(viewModel, lifecycle) {\n" +
                    "        parent.uiEvents.collectWithLifecycle(lifecycle) { }\n" +
                    "    }\n" +
                    "}\n",
            )
            plant(
                dir,
                "foo.presentation",
                "SharedWithInit",
                "fun a() {\n" +
                    "    LaunchedEffect(viewModel, lifecycle) {\n" +
                    "        viewModel.init()\n" +
                    "        viewModel.uiEvents.collectWithLifecycle(lifecycle) { }\n" +
                    "    }\n" +
                    "}\n",
            )
            plant(
                dir,
                "foo.presentation",
                "NoEffect",
                "fun a() {\n" +
                    "    LaunchedEffect(viewModel, lifecycle) { }\n" +
                    "    viewModel.uiEvents.collectWithLifecycle(lifecycle) { }\n" +
                    "}\n",
            )

            val result = UiEventRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                ownEffect("NoEffect.kt", "viewModel", "lifecycle"),
                ownEffect("OtherScreenKey.kt", "parent", "lifecycle"),
                ownEffect("SharedWithInit.kt", "viewModel", "lifecycle"),
                ownEffect("UnitKey.kt", "viewModel", "lifecycle"),
            )
        }

        @Test
        fun `Deve aceitar o evento quando o membro tem propriedade comum`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    sealed interface UiEvent {\n" +
                    "        val id: Int\n" +
                    "        data class ShowA(override val id: Int) : UiEvent\n" +
                    "    }\n" +
                    "}\n",
            )

            val result = UiEventRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o membro do evento quando ele é declarado fora do corpo`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "FooViewModel",
                "class FooViewModel : ViewModel() {\n" +
                    "    data object Snackbar : UiEvent\n" +
                    "    sealed interface UiEvent\n" +
                    "}\n" +
                    "data object Toast : FooViewModel.UiEvent\n",
            )

            val result = UiEventRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("Snackbar", "Toast").map {
                "FooViewModel.kt: o evento `$it` deve ser declarado dentro do `UiEvent`"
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

    private fun verb(file: String, name: String) =
        "$file: o evento `$name` deve começar por Show, Close, Finish, Navigate, Request, " +
            "Scroll, Register, Validate, Exit ou Edit"

    private fun ownEffect(file: String, screen: String, lifecycle: String) =
        "$file: a coleta de `$screen.uiEvents` deve ficar num " +
            "`LaunchedEffect($screen, $lifecycle)` sem `init()`"

    private fun unbuffered(file: String) =
        "$file: o canal deve ser `Channel(Channel.BUFFERED)`"
}
