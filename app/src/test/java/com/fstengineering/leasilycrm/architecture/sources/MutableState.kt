package com.fstengineering.leasilycrm.architecture.sources

import com.lemonappdev.konsist.api.declaration.KoPropertyDeclaration

/** Tipos e construtores de estado que muda sem `var`: coleções, arrays, átomos e buffers. */
object MutableState {
    private val getter = Regex("""(?<![.\w])get\s*\(\s*\)\s*[:={]""")
    val holder = Regex(
        """\w*Mutable\w*|\bmutable\w*Of\b|""" +
            """\w*(?:ArrayList|HashMap|HashSet|ArrayDeque|LinkedList)\b|""" +
            """\b(?:arrayList|hash(?:Map|Set)|linked(?:Map|Set|String)|sorted(?:Map|Set))Of\b|""" +
            """\b\w*Array(?:Of(?:Nulls)?)?\b|\barrayOf\w*|\bAtomic\w+|""" +
            """\bStringBu(?:ilder|ffer)\b|\b(?:Tree(?:Map|Set)|PriorityQueue)\b|""" +
            """\b(?:CopyOnWriteArraySet|SnapshotState(?:List|Map))\b|""" +
            """\b(?:ConcurrentLinked|LinkedBlocking)(?:Queue|Deque)\b""",
    )

    /**
     * A propriedade guarda ou expõe o estado pelo tipo declarado, pelo valor inicial ou pelo
     * delegate. O nome dela e o corpo do getter ficam fora: o nome não guarda estado, e o que o
     * getter cria é local.
     */
    fun isHeldBy(property: KoPropertyDeclaration): Boolean {
        val name = Regex("""\b${Regex.escape(property.name)}\b""")
        val declaration = ExecutableCode.of(property.text)
            .split(getter)
            .first()
            .replaceFirst(name, " ")

        return holder.containsMatchIn(declaration)
    }
}
