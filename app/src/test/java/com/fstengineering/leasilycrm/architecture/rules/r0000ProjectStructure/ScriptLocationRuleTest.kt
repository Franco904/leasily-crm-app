package com.fstengineering.leasilycrm.architecture.rules.r0000ProjectStructure

import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ScriptLocationRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o script quando ele está fora da pasta de scripts da raiz`() {
            val paths = listOf("seed.sql", "app/scripts/format.sh", "ci/check.py", "scriptsx/a.sh")

            val result = ScriptLocationRule.violations(paths)

            result shouldBeEqualTo listOf(
                "app/scripts/format.sh",
                "ci/check.py",
                "scriptsx/a.sh",
                "seed.sql",
            ).map { "$it: o script (`.py`, `.sh`, `.sql`) deve ficar em `scripts/`" }
        }

        @Test
        fun `Deve aceitar o arquivo quando é script em scripts ou tem outra extensão`() {
            val paths = listOf(
                "scripts/seed/seed.sql",
                "scripts/format/format.sh",
                "scripts/tools/check.py",
                "gradlew",
                "sh",
                "build.gradle.kts",
                "docs/seed.sql.md",
            )

            val result = ScriptLocationRule.violations(paths)

            result.shouldBeEmpty()
        }
    }
}
