package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ManifestRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o manifesto quando contorna a recriação da tela`() {
            val manifests = mapOf(
                "src/main/AndroidManifest.xml" to
                    "<activity android:configChanges=\"orientation\" />",
                "src/dev/AndroidManifest.xml" to "<activity android:configChanges = \"locale\" />",
            )

            val result = ManifestRule.violations(manifests)

            result shouldBeEqualTo listOf(
                "src/dev/AndroidManifest.xml",
                "src/main/AndroidManifest.xml",
            ).map { "$it: o manifesto não deve declarar `android:configChanges`" }
        }

        @Test
        fun `Deve aceitar o manifesto quando só cita o atributo em comentário`() {
            val manifests = mapOf(
                "src/main/AndroidManifest.xml" to
                    "<!-- android:configChanges=\"locale\"\n fora -->\n<activity android:name=\".A\" />",
            )

            val result = ManifestRule.violations(manifests)

            result.shouldBeEmpty()
        }
    }
}
