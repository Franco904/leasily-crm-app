package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope

object ParcelableRule {
    private val manualSerialization = Regex(
        """\bjava\.io\.(?:Serializable\b|\*)|""" +
            """\b(?:writeToParcel|describeContents)\b|""" +
            """\bParcelable\.(?:ClassLoader)?Creator\b""",
    )

    /**
     * O código de produção não deve usar `java.io.Serializable` nem implementar `Parcelable` à
     * mão: o model que precisa ser guardado deve usar `@Parcelize`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { file ->
            manualSerialization.findAll(TestSources.code(file))
                .map { it.value }
                .distinct()
                .map {
                    "${file.nameWithExtension}: o app não deve usar `$it`; anote o tipo com " +
                        "`@Parcelize`"
                }
                .toList()
        }
        .sorted()
}
