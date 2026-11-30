package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

object ManifestRule {
    private val comment = Regex("""<!--[\s\S]*?-->""")
    private val configChanges = Regex("""\bandroid:configChanges\s*=""")

    /**
     * Avalia os [manifests], um mapa <caminho → conteúdo>, porque a Activity deve recriar quando a
     * configuração muda:
     *
     * - o manifesto não deve declarar `android:configChanges`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(manifests: Map<String, String>): List<String> = manifests
        .filterValues { configChanges.containsMatchIn(comment.replace(it, " ")) }
        .keys
        .map { "$it: o manifesto não deve declarar `android:configChanges`" }
        .sorted()
}
