package com.fstengineering.leasilycrm.architecture.sources

import com.lemonappdev.konsist.api.declaration.KoPropertyDeclaration

/** Tipos e construtores de estado que muda sem `var`: coleções, arrays, átomos e buffers. */
object MutableState {
    private val getter = Regex("""(?<![.\w])get\s*\(\s*\)\s*[:={]""")
    val holder = Regex(
        """\w*Mutable\w*|\bmutable\w*Of\b|""" +
            """\w*(?:ArrayList|HashMap|HashSet|ArrayDeque|LinkedList)\b|""" +
            """\b(?:arrayList|hash(?:Map|Set)|linked(?:Map|Set|String)|sorted(?:Map|Set))Of\b|""" +
            """\b\w*Array(?:Of(?:Nulls)?)?\b|\barrayOf\w*|\bAtomic\w+|\bStringBu(?:ilder|ffer)\b""",
    )

    /**
     * A propriedade guarda ou expõe o estado pelo tipo declarado, pelo valor inicial ou pelo
     * delegate. O corpo do getter fica fora: o que ele cria é local.
     */
    fun isHeldBy(property: KoPropertyDeclaration): Boolean {
        val declaration = ExecutableCode.of(property.text).split(getter).first()

        return holder.containsMatchIn(declaration)
    }
}
