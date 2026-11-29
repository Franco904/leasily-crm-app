package com.fstengineering.leasilycrm.architecture.sources

/** Tipos e construtores de estado que muda sem `var`: coleções, arrays, átomos e buffers. */
object MutableState {
    val holder = Regex(
        """\w*Mutable\w*|\bmutable\w*Of\b|""" +
            """\w*(?:ArrayList|HashMap|HashSet|ArrayDeque|LinkedList)\b|""" +
            """\b(?:arrayList|hash(?:Map|Set)|linked(?:Map|Set|String)|sorted(?:Map|Set))Of\b|""" +
            """\b\w*Array(?:Of(?:Nulls)?)?\b|\barrayOf\w*|\bAtomic\w+|\bStringBu(?:ilder|ffer)\b""",
    )
}
