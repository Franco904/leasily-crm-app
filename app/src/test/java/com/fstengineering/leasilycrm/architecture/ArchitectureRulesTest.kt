package com.fstengineering.leasilycrm.architecture

import com.fstengineering.leasilycrm.architecture.parsers.ReadmeModules
import com.fstengineering.leasilycrm.architecture.rules.CompositionRootRule
import com.fstengineering.leasilycrm.architecture.rules.ContextBoundaryRule
import com.fstengineering.leasilycrm.architecture.rules.InstrumentedTestApisRule
import com.fstengineering.leasilycrm.architecture.rules.InternalVisibilityRule
import com.fstengineering.leasilycrm.architecture.rules.ManifestRule
import com.fstengineering.leasilycrm.architecture.rules.ModulePackagesRule
import com.fstengineering.leasilycrm.architecture.rules.ParcelableRule
import com.fstengineering.leasilycrm.architecture.rules.PresentationModelsRule
import com.fstengineering.leasilycrm.architecture.rules.TestApisRule
import com.fstengineering.leasilycrm.architecture.rules.TestDeclarationsRule
import com.fstengineering.leasilycrm.architecture.rules.TestFileRule
import com.fstengineering.leasilycrm.architecture.rules.TestImportsRule
import com.fstengineering.leasilycrm.architecture.rules.TestNamesRule
import com.fstengineering.leasilycrm.architecture.rules.UiEventRule
import com.fstengineering.leasilycrm.architecture.rules.UnitTestApisRule
import com.fstengineering.leasilycrm.architecture.rules.UnitTestDaoRule
import com.fstengineering.leasilycrm.architecture.rules.UnitTestGroupsRule
import com.fstengineering.leasilycrm.architecture.rules.UnitTestImportsRule
import com.fstengineering.leasilycrm.architecture.rules.UnitTestMissingGroupsRule
import com.fstengineering.leasilycrm.architecture.rules.UnitTestViewModelRule
import com.fstengineering.leasilycrm.architecture.rules.ViewModelBaseRule
import com.fstengineering.leasilycrm.architecture.rules.ViewModelContractRule
import com.fstengineering.leasilycrm.architecture.rules.ViewModelStateRule
import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.io.File

class ArchitectureRulesTest {
    @Nested
    @DisplayName("Estrutura do projeto (README)")
    inner class ProjectStructureTests {
        @Test
        fun `Deve manter os pacotes de primeiro nível iguais aos módulos do README quando o código de produção evolui`() {
            val readme = File(Konsist.projectRootPath, "README.md").readText()

            val result = ModulePackagesRule.violations(
                scope = Konsist.scopeFromProduction(),
                documentedModules = ReadmeModules.parse(readme).keys,
            )

            result shouldBeEqualTo emptyList()
        }

        @Test
        fun `Deve manter cada módulo na fronteira do seu contexto quando o código evolui`() {
            val readme = File(Konsist.projectRootPath, "README.md").readText()

            val result = ContextBoundaryRule.violations(
                scope = Konsist.scopeFromProject(),
                contexts = ReadmeModules.parse(readme),
            )

            result shouldBeEqualTo emptyList()
        }

        @Test
        fun `Deve manter o composition root nos membros e imports do seu papel quando o código evolui`() {
            val result = CompositionRootRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }
    }

    @Nested
    @DisplayName("Padrões comuns de teste (0002)")
    inner class CommonTestGuidelineTests {
        @Test
        fun `Deve manter os nomes dos testes no template quando o código de teste evolui`() {
            val result = TestNamesRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }

        @Test
        fun `Deve espelhar cada arquivo de teste no arquivo de produção quando o código de teste evolui`() {
            val result = TestFileRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }

        @Test
        fun `Deve manter os testes sem APIs proibidas quando o código de teste evolui`() {
            val result = TestApisRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }

        @Test
        fun `Deve manter cada teste no JUnit do seu nível e nas asserções do kluent quando o código de teste evolui`() {
            val result = TestImportsRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }

        @Test
        fun `Deve manter as declarações dos testes na ordem da diretriz quando o código de teste evolui`() {
            val result = TestDeclarationsRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }
    }

    @Nested
    @DisplayName("Testes unitários (0003)")
    inner class UnitTestGuidelineTests {
        @Test
        fun `Deve agrupar os testes por método público do SUT quando o código de teste evolui`() {
            val result = UnitTestGroupsRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }

        @Test
        fun `Deve cobrir cada método público do SUT com um grupo de testes quando o código de teste evolui`() {
            val result = UnitTestMissingGroupsRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }

        @Test
        fun `Deve manter os testes de unidade nas fronteiras de imports quando o código de teste evolui`() {
            val result = UnitTestImportsRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }

        @Test
        fun `Deve manter os testes de unidade sem bloqueio de coroutine e com mocks relaxados só em Unit quando o código de teste evolui`() {
            val result = UnitTestApisRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }

        @Test
        fun `Deve manter os Daos fora dos testes de unidade quando o código de teste evolui`() {
            val result = UnitTestDaoRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }
    }

    @Nested
    @DisplayName("Testes instrumentados (0004)")
    inner class InstrumentedTestGuidelineTests {
        @Test
        fun `Deve manter os testes instrumentados nas APIs do seu nível quando o código de teste evolui`() {
            val result = InstrumentedTestApisRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }
    }

    @Nested
    @DisplayName("Testes de ViewModel (0005)")
    inner class ViewModelTestGuidelineTests {
        @Test
        fun `Deve anotar os testes de tela com o dispatcher de teste quando o código de teste evolui`() {
            val result = UnitTestViewModelRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }
    }

    @Nested
    @DisplayName("Apresentação (0006)")
    inner class PresentationGuidelineTests {
        @Test
        fun `Deve manter as telas independentes da aplicação quando o código evolui`() {
            val result = ViewModelBaseRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }

        @Test
        fun `Deve manter os models de tela imutáveis e só com estado quando o código evolui`() {
            val result = PresentationModelsRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }

        @Test
        fun `Deve manter a serialização dos models gerada quando o código evolui`() {
            val result = ParcelableRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }

        @Test
        fun `Deve manter o estado das telas privado para escrita quando o código evolui`() {
            val result = ViewModelStateRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }

        @Test
        fun `Deve manter o contrato público das telas quando o código evolui`() {
            val result = ViewModelContractRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }

        @Test
        fun `Deve manter os eventos das telas sem descarte quando o código evolui`() {
            val result = UiEventRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }

        @Test
        fun `Deve manter as declarações visíveis ao app ou privadas quando o código evolui`() {
            val result = InternalVisibilityRule.violations(Konsist.scopeFromProject())

            result shouldBeEqualTo emptyList()
        }

        @Test
        fun `Deve manter a recriação padrão das telas quando o manifesto evolui`() {
            val manifests = File(Konsist.projectRootPath, "app/src")
                .walk()
                .filter { it.name == "AndroidManifest.xml" }
                .associate { it.relativeTo(File(Konsist.projectRootPath)).path to it.readText() }

            val result = ManifestRule.violations(manifests)

            manifests.isEmpty() shouldBeEqualTo false
            result shouldBeEqualTo emptyList()
        }
    }
}
