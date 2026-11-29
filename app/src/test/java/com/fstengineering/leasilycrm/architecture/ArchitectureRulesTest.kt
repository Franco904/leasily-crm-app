package com.fstengineering.leasilycrm.architecture

import com.fstengineering.leasilycrm.architecture.parsers.ReadmeModules
import com.fstengineering.leasilycrm.architecture.rules.ApplicationInvariantRule
import com.fstengineering.leasilycrm.architecture.rules.ApplicationModelsRule
import com.fstengineering.leasilycrm.architecture.rules.ClockRule
import com.fstengineering.leasilycrm.architecture.rules.ComposableRule
import com.fstengineering.leasilycrm.architecture.rules.CompositionRootRule
import com.fstengineering.leasilycrm.architecture.rules.ContextBoundaryRule
import com.fstengineering.leasilycrm.architecture.rules.CoroutineContextRule
import com.fstengineering.leasilycrm.architecture.rules.CrashRule
import com.fstengineering.leasilycrm.architecture.rules.DomainErrorRule
import com.fstengineering.leasilycrm.architecture.rules.DomainIsolationRule
import com.fstengineering.leasilycrm.architecture.rules.DomainModelRule
import com.fstengineering.leasilycrm.architecture.rules.DomainServiceRule
import com.fstengineering.leasilycrm.architecture.rules.InstrumentedTestApisRule
import com.fstengineering.leasilycrm.architecture.rules.InternalVisibilityRule
import com.fstengineering.leasilycrm.architecture.rules.LayerImportRule
import com.fstengineering.leasilycrm.architecture.rules.ManifestRule
import com.fstengineering.leasilycrm.architecture.rules.ModelPackageRule
import com.fstengineering.leasilycrm.architecture.rules.ModifierRule
import com.fstengineering.leasilycrm.architecture.rules.ModulePackagesRule
import com.fstengineering.leasilycrm.architecture.rules.ParcelableRule
import com.fstengineering.leasilycrm.architecture.rules.PresentationModelsRule
import com.fstengineering.leasilycrm.architecture.rules.TestApisRule
import com.fstengineering.leasilycrm.architecture.rules.TestDeclarationsRule
import com.fstengineering.leasilycrm.architecture.rules.TestFileRule
import com.fstengineering.leasilycrm.architecture.rules.TestImportsRule
import com.fstengineering.leasilycrm.architecture.rules.TestMocksRule
import com.fstengineering.leasilycrm.architecture.rules.TestNamesRule
import com.fstengineering.leasilycrm.architecture.rules.UiEventRule
import com.fstengineering.leasilycrm.architecture.rules.UiScopeRule
import com.fstengineering.leasilycrm.architecture.rules.UnitTestApisRule
import com.fstengineering.leasilycrm.architecture.rules.UnitTestDaoRule
import com.fstengineering.leasilycrm.architecture.rules.UnitTestGroupsRule
import com.fstengineering.leasilycrm.architecture.rules.UnitTestImportsRule
import com.fstengineering.leasilycrm.architecture.rules.UnitTestMissingGroupsRule
import com.fstengineering.leasilycrm.architecture.rules.UnitTestViewModelRule
import com.fstengineering.leasilycrm.architecture.rules.UseCaseRule
import com.fstengineering.leasilycrm.architecture.rules.ViewModelBaseRule
import com.fstengineering.leasilycrm.architecture.rules.ViewModelContractRule
import com.fstengineering.leasilycrm.architecture.rules.ViewModelStateRule
import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldNotBeEmpty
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

            val ruleViolations = ModulePackagesRule.violations(
                scope = Konsist.scopeFromProduction(),
                documentedModules = ReadmeModules.parse(readme).keys,
            )

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter cada módulo na fronteira do seu contexto quando o código evolui`() {
            val readme = File(Konsist.projectRootPath, "README.md").readText()

            val ruleViolations = ContextBoundaryRule.violations(
                scope = Konsist.scopeFromProject(),
                contexts = ReadmeModules.parse(readme),
            )

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter o composition root nos membros e imports do seu papel quando o código evolui`() {
            val ruleViolations = CompositionRootRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("Arquitetura transversal")
    inner class CrossCuttingTests {
        @Test
        fun `Deve manter cada model no pacote do seu sufixo quando o código evolui`() {
            val ruleViolations = ModelPackageRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter a leitura do relógio nos provedores quando o código evolui`() {
            val ruleViolations = ClockRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter a produção dos erros de domínio no domínio quando o código evolui`() {
            val ruleViolations = DomainErrorRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter a troca de contexto na infra quando o código evolui`() {
            val ruleViolations = CoroutineContextRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter o crash na infra quando o código evolui`() {
            val ruleViolations = CrashRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter a dependência entre camadas quando o código evolui`() {
            val ruleViolations = LayerImportRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("Padrões comuns de teste (0002)")
    inner class CommonTestGuidelineTests {
        @Test
        fun `Deve manter os mocks só nas fronteiras quando o código evolui`() {
            val ruleViolations = TestMocksRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os nomes dos testes no template quando o código de teste evolui`() {
            val ruleViolations = TestNamesRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve espelhar cada arquivo de teste no arquivo de produção quando o código de teste evolui`() {
            val ruleViolations = TestFileRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os testes sem APIs proibidas quando o código de teste evolui`() {
            val ruleViolations = TestApisRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter cada teste no JUnit do seu nível e nas asserções do kluent quando o código de teste evolui`() {
            val ruleViolations = TestImportsRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter as declarações dos testes na ordem da diretriz quando o código de teste evolui`() {
            val ruleViolations = TestDeclarationsRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("Testes unitários (0003)")
    inner class UnitTestGuidelineTests {
        @Test
        fun `Deve agrupar os testes por método público do SUT quando o código de teste evolui`() {
            val ruleViolations = UnitTestGroupsRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve cobrir cada método público do SUT com um grupo de testes quando o código de teste evolui`() {
            val ruleViolations = UnitTestMissingGroupsRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os testes de unidade nas fronteiras de imports quando o código de teste evolui`() {
            val ruleViolations = UnitTestImportsRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os testes de unidade sem bloqueio de coroutine e com mocks relaxados só em Unit quando o código de teste evolui`() {
            val ruleViolations = UnitTestApisRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os Daos fora dos testes de unidade quando o código de teste evolui`() {
            val ruleViolations = UnitTestDaoRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("Testes instrumentados (0004)")
    inner class InstrumentedTestGuidelineTests {
        @Test
        fun `Deve manter os testes instrumentados nas APIs do seu nível quando o código de teste evolui`() {
            val ruleViolations = InstrumentedTestApisRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("Testes de ViewModel (0005)")
    inner class ViewModelTestGuidelineTests {
        @Test
        fun `Deve anotar os testes de tela com o dispatcher de teste quando o código de teste evolui`() {
            val ruleViolations = UnitTestViewModelRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("Apresentação (0006)")
    inner class PresentationGuidelineTests {
        @Test
        fun `Deve manter as telas independentes da aplicação quando o código evolui`() {
            val ruleViolations = ViewModelBaseRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os models de tela imutáveis e só com estado quando o código evolui`() {
            val ruleViolations = PresentationModelsRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter a serialização dos models gerada quando o código evolui`() {
            val ruleViolations = ParcelableRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter o estado das telas privado para escrita quando o código evolui`() {
            val ruleViolations = ViewModelStateRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter o contrato público das telas quando o código evolui`() {
            val ruleViolations = ViewModelContractRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os eventos das telas sem descarte quando o código evolui`() {
            val ruleViolations = UiEventRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter as declarações visíveis ao app ou privadas quando o código evolui`() {
            val ruleViolations = InternalVisibilityRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os composables reutilizáveis quando o código evolui`() {
            val ruleViolations = ComposableRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter o encadeamento de Modifier no formato quando o código evolui`() {
            val ruleViolations = ModifierRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter o trabalho das telas fora do escopo de composição quando o código evolui`() {
            val ruleViolations = UiScopeRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter a recriação padrão das telas quando o manifesto evolui`() {
            val manifests = File(Konsist.projectRootPath, "app/src")
                .walk()
                .filter { it.name == "AndroidManifest.xml" }
                .associate { it.relativeTo(File(Konsist.projectRootPath)).path to it.readText() }

            val ruleViolations = ManifestRule.violations(manifests)

            manifests.shouldNotBeEmpty()
            ruleViolations.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("Aplicação (0007)")
    inner class ApplicationGuidelineTests {
        @Test
        fun `Deve manter os casos de uso no formato da camada quando o código evolui`() {
            val ruleViolations = UseCaseRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter a invariante fora da aplicação quando o código evolui`() {
            val ruleViolations = ApplicationInvariantRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os models de aplicação no formato da camada quando o código evolui`() {
            val ruleViolations = ApplicationModelsRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("Domínio (0008)")
    inner class DomainGuidelineTests {
        @Test
        fun `Deve manter o domínio puro quando o código evolui`() {
            val ruleViolations = DomainIsolationRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter as entidades e os Value Objects no formato quando o código evolui`() {
            val ruleViolations = DomainModelRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os serviços de domínio sem estado e sem mock quando o código evolui`() {
            val ruleViolations = DomainServiceRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }
    }
}
