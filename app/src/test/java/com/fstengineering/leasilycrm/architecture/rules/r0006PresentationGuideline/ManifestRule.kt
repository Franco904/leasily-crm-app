package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

object ManifestRule {
    private val comment = Regex("""<!--[\s\S]*?-->""")
    private val configChanges = Regex("""\bandroid:configChanges\s*=""")

    /**
     * O manifesto não deve declarar `android:configChanges`: a Activity deve recriar quando a
     * configuração muda. [manifests] é <caminho → conteúdo>.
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
