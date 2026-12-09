package com.fstengineering.leasilycrm

import com.fstengineering.leasilycrm.parsers.Glossary
import com.fstengineering.leasilycrm.parsers.ReadmeModules
import com.fstengineering.leasilycrm.rules.r0000ProjectStructure.CompositionRootRule
import com.fstengineering.leasilycrm.rules.r0000ProjectStructure.ContextBoundaryRule
import com.fstengineering.leasilycrm.rules.r0000ProjectStructure.ModulePackagesRule
import com.fstengineering.leasilycrm.rules.r0000ProjectStructure.ScriptLocationRule
import com.fstengineering.leasilycrm.rules.r0001CrossCutting.BaseErrorRule
import com.fstengineering.leasilycrm.rules.r0001CrossCutting.ClockRule
import com.fstengineering.leasilycrm.rules.r0001CrossCutting.CoroutineContextRule
import com.fstengineering.leasilycrm.rules.r0001CrossCutting.CrashRule
import com.fstengineering.leasilycrm.rules.r0001CrossCutting.DomainErrorRule
import com.fstengineering.leasilycrm.rules.r0001CrossCutting.ExceptionCatchRule
import com.fstengineering.leasilycrm.rules.r0001CrossCutting.ExceptionLoggerRule
import com.fstengineering.leasilycrm.rules.r0001CrossCutting.InstantiationRule
import com.fstengineering.leasilycrm.rules.r0001CrossCutting.LayerImportRule
import com.fstengineering.leasilycrm.rules.r0001CrossCutting.LibraryImportRule
import com.fstengineering.leasilycrm.rules.r0001CrossCutting.MapperRule
import com.fstengineering.leasilycrm.rules.r0001CrossCutting.ModelInstantiationRule
import com.fstengineering.leasilycrm.rules.r0001CrossCutting.ModelPackageRule
import com.fstengineering.leasilycrm.rules.r0002CommonTestGuideline.TestApisRule
import com.fstengineering.leasilycrm.rules.r0002CommonTestGuideline.TestDeclarationsRule
import com.fstengineering.leasilycrm.rules.r0002CommonTestGuideline.TestFileRule
import com.fstengineering.leasilycrm.rules.r0002CommonTestGuideline.TestImportsRule
import com.fstengineering.leasilycrm.rules.r0002CommonTestGuideline.TestMocksRule
import com.fstengineering.leasilycrm.rules.r0002CommonTestGuideline.TestNamesRule
import com.fstengineering.leasilycrm.rules.r0002CommonTestGuideline.TestSuppressionRule
import com.fstengineering.leasilycrm.rules.r0003UnitTestGuideline.UnitTestApisRule
import com.fstengineering.leasilycrm.rules.r0003UnitTestGuideline.UnitTestDaoRule
import com.fstengineering.leasilycrm.rules.r0003UnitTestGuideline.UnitTestGroupsRule
import com.fstengineering.leasilycrm.rules.r0003UnitTestGuideline.UnitTestImportsRule
import com.fstengineering.leasilycrm.rules.r0003UnitTestGuideline.UnitTestMissingGroupsRule
import com.fstengineering.leasilycrm.rules.r0004InstrumentedTestGuideline.InstrumentedTestApisRule
import com.fstengineering.leasilycrm.rules.r0005ViewModelTestGuideline.UnitTestViewModelRule
import com.fstengineering.leasilycrm.rules.r0006PresentationGuideline.ComposableRule
import com.fstengineering.leasilycrm.rules.r0006PresentationGuideline.InternalVisibilityRule
import com.fstengineering.leasilycrm.rules.r0006PresentationGuideline.ManifestRule
import com.fstengineering.leasilycrm.rules.r0006PresentationGuideline.ModifierRule
import com.fstengineering.leasilycrm.rules.r0006PresentationGuideline.ParcelableRule
import com.fstengineering.leasilycrm.rules.r0006PresentationGuideline.PresentationModelsRule
import com.fstengineering.leasilycrm.rules.r0006PresentationGuideline.UiEventRule
import com.fstengineering.leasilycrm.rules.r0006PresentationGuideline.UiScopeRule
import com.fstengineering.leasilycrm.rules.r0006PresentationGuideline.ViewModelBaseRule
import com.fstengineering.leasilycrm.rules.r0006PresentationGuideline.ViewModelContractRule
import com.fstengineering.leasilycrm.rules.r0006PresentationGuideline.ViewModelStateRule
import com.fstengineering.leasilycrm.rules.r0007ApplicationGuideline.ApplicationInvariantRule
import com.fstengineering.leasilycrm.rules.r0007ApplicationGuideline.ApplicationModelsRule
import com.fstengineering.leasilycrm.rules.r0007ApplicationGuideline.UseCaseRule
import com.fstengineering.leasilycrm.rules.r0008DomainGuideline.DomainIsolationRule
import com.fstengineering.leasilycrm.rules.r0008DomainGuideline.DomainModelRule
import com.fstengineering.leasilycrm.rules.r0008DomainGuideline.DomainServiceRule
import com.fstengineering.leasilycrm.rules.r0009InfraGuideline.DataSourceRule
import com.fstengineering.leasilycrm.rules.r0009InfraGuideline.EntityPackageRule
import com.fstengineering.leasilycrm.rules.r0009InfraGuideline.InfraNamingRule
import com.fstengineering.leasilycrm.rules.r0010InterfaceDesignGuideline.GlobalStateRule
import com.fstengineering.leasilycrm.rules.r0010InterfaceDesignGuideline.InterfaceRule
import com.fstengineering.leasilycrm.rules.r0010InterfaceDesignGuideline.PartialMockRule
import com.fstengineering.leasilycrm.rules.r0011ErrorHandlingGuideline.DebugLogRule
import com.fstengineering.leasilycrm.rules.r0011ErrorHandlingGuideline.ErrorWhenRule
import com.fstengineering.leasilycrm.rules.r0011ErrorHandlingGuideline.GenericCatchRule
import com.fstengineering.leasilycrm.rules.r0011ErrorHandlingGuideline.UnrecoverableCatchRule
import com.fstengineering.leasilycrm.rules.r0012CommentsGuideline.CommentedCodeRule
import com.fstengineering.leasilycrm.rules.r0012CommentsGuideline.DeclarationCommentRule
import com.fstengineering.leasilycrm.rules.r0012CommentsGuideline.HiddenKDocRule
import com.fstengineering.leasilycrm.rules.r0012CommentsGuideline.IssueNumberRule
import com.fstengineering.leasilycrm.rules.r0012CommentsGuideline.MaskingKDocRule
import com.fstengineering.leasilycrm.rules.r0012CommentsGuideline.TodoRule
import com.fstengineering.leasilycrm.rules.r0013NamingGuideline.AccentRule
import com.fstengineering.leasilycrm.rules.r0013NamingGuideline.ExtraWordRule
import com.fstengineering.leasilycrm.rules.r0013NamingGuideline.GlossaryVocabularyRule
import com.fstengineering.leasilycrm.rules.r0013NamingGuideline.PrepositionRule
import com.fstengineering.leasilycrm.rules.r0013NamingGuideline.QualifiedNameRule
import com.fstengineering.leasilycrm.rules.r0013NamingGuideline.SingleLetterNameRule
import com.fstengineering.leasilycrm.rules.r0014CodeLayoutGuideline.FormatterSuppressionRule
import com.fstengineering.leasilycrm.sources.VersionedFiles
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
                scope = Konsist.scopeFromProduction(moduleName = "app"),
                documentedModules = ReadmeModules.parse(readme).keys,
            )

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter cada módulo na fronteira do seu contexto quando o código evolui`() {
            val readme = File(Konsist.projectRootPath, "README.md").readText()

            val ruleViolations = ContextBoundaryRule.violations(
                scope = Konsist.scopeFromModule("app"),
                contexts = ReadmeModules.parse(readme),
            )

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter o composition root nos membros e imports do seu papel quando o código evolui`() {
            val ruleViolations = CompositionRootRule.violations(Konsist.scopeFromModule("app"))

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os scripts na pasta de scripts quando o repositório evolui`() {
            val paths = VersionedFiles.paths(root = File(Konsist.projectRootPath))

            val ruleViolations = ScriptLocationRule.violations(paths)

            paths.shouldNotBeEmpty()
            ruleViolations.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("Glossário")
    inner class GlossaryTests {
        @Test
        fun `Deve manter o glossário no formato que as regras leem quando ele evolui`() {
            val glossary = File(Konsist.projectRootPath, "GLOSSARY.md").readText()

            val ruleViolations = Glossary.violations(glossary)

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
        fun `Deve manter a criação dos colaboradores na injeção quando o código evolui`() {
            val ruleViolations = InstantiationRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter a instanciação do model no companion object quando o código evolui`() {
            val ruleViolations = ModelInstantiationRule.violations(Konsist.scopeFromProject())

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

        @Test
        fun `Deve manter o catálogo de erros fechado e sem causa quando o código evolui`() {
            val ruleViolations = BaseErrorRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter a captura de exceção fora do domínio, da aplicação e do banco quando o código evolui`() {
            val ruleViolations = ExceptionCatchRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter o registro de falha na infra quando o código evolui`() {
            val ruleViolations = ExceptionLoggerRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter as bibliotecas externas na sua fronteira quando o código evolui`() {
            val ruleViolations = LibraryImportRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os mappers no formato quando o código evolui`() {
            val ruleViolations = MapperRule.violations(Konsist.scopeFromProject())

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

        @Test
        fun `Deve manter os testes ligados e sem supressão quando o código de teste evolui`() {
            val files = versionedFiles()

            val ruleViolations = TestSuppressionRule.violations(files)

            files.shouldNotBeEmpty()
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
        fun `Deve manter os serviços de domínio como objetos sem mock quando o código evolui`() {
            val ruleViolations = DomainServiceRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("Infra (0009)")
    inner class InfraGuidelineTests {
        @Test
        fun `Deve manter o acesso ao banco no formato da camada quando o código evolui`() {
            val ruleViolations = DataSourceRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os nomes da infra no vocabulário da diretriz quando o código evolui`() {
            val ruleViolations = InfraNamingRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter o schema do banco sem módulo dono quando o código evolui`() {
            val ruleViolations = EntityPackageRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("Design de interfaces (0010)")
    inner class InterfaceDesignGuidelineTests {
        @Test
        fun `Deve manter as interfaces com 2 ou mais implementações e sem Impl quando o código evolui`() {
            val ruleViolations = InterfaceRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter o código sem estado mutável global quando evolui`() {
            val ruleViolations = GlobalStateRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os testes sem mock parcial quando o código evolui`() {
            val ruleViolations = PartialMockRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("Tratamento de erros (0011)")
    inner class ErrorHandlingGuidelineTests {
        @Test
        fun `Deve manter a captura genérica na borda quando o código evolui`() {
            val ruleViolations = GenericCatchRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter o irrecuperável sem captura quando o código evolui`() {
            val ruleViolations = UnrecoverableCatchRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os casos de erro listados quando o código evolui`() {
            val ruleViolations = ErrorWhenRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter o log restrito ao debug quando o código evolui`() {
            val ruleViolations = DebugLogRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("Comentários (0012)")
    inner class CommentsGuidelineTests {
        @Test
        fun `Deve manter os comentários sem número de issue quando o repositório evolui`() {
            val files = versionedFiles()

            val ruleViolations = IssueNumberRule.violations(files)

            files.shouldNotBeEmpty()
            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter o repositório sem TODO no código quando ele evolui`() {
            val files = versionedFiles()

            val ruleViolations = TodoRule.violations(files)

            files.shouldNotBeEmpty()
            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter a declaração escondida sem KDoc quando o código evolui`() {
            val files = versionedFiles()

            val ruleViolations = HiddenKDocRule.violations(files)

            files.shouldNotBeEmpty()
            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter a declaração sem comentário de linha acima quando o código evolui`() {
            val files = versionedFiles()

            val ruleViolations = DeclarationCommentRule.violations(files)

            files.shouldNotBeEmpty()
            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter o mascaramento declarado no KDoc quando o código evolui`() {
            val ruleViolations = MaskingKDocRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter o repositório sem código comentado quando ele evolui`() {
            val files = versionedFiles()

            val ruleViolations = CommentedCodeRule.violations(files)

            files.shouldNotBeEmpty()
            ruleViolations.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("Nomes (0013)")
    inner class NamingGuidelineTests {
        @Test
        fun `Deve manter as camadas de negócio sem palavra extra no nome quando elas evoluem`() {
            val files = versionedFiles()

            val ruleViolations = ExtraWordRule.violations(files)

            files.shouldNotBeEmpty()
            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter o nome de uma letra no conjunto fechado quando o código evolui`() {
            val files = versionedFiles()

            val ruleViolations = SingleLetterNameRule.violations(files)

            files.shouldNotBeEmpty()
            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os nomes e caminhos sem acento quando o repositório evolui`() {
            val files = versionedFiles()

            val ruleViolations = AccentRule.violations(files)

            files.shouldNotBeEmpty()
            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os termos do glossário sem preposição quando o código evolui`() {
            val files = versionedFiles()
            val glossary = File(Konsist.projectRootPath, "GLOSSARY.md").readText()

            val ruleViolations = PrepositionRule.violations(files, glossary)

            files.shouldNotBeEmpty()
            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os nomes sem termo a evitar do glossário quando o código evolui`() {
            val files = versionedFiles()
            val glossary = File(Konsist.projectRootPath, "GLOSSARY.md").readText()

            val ruleViolations = GlossaryVocabularyRule.violations(files, glossary)

            files.shouldNotBeEmpty()
            ruleViolations.shouldBeEmpty()
        }

        @Test
        fun `Deve manter os tipos citados pelo nome simples quando o código evolui`() {
            val files = versionedFiles()

            val ruleViolations = QualifiedNameRule.violations(files)

            files.shouldNotBeEmpty()
            ruleViolations.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("Layout de código (0014)")
    inner class CodeLayoutGuidelineTests {
        @Test
        fun `Deve manter o formatador ligado em todo o código quando ele evolui`() {
            val files = versionedFiles()

            val ruleViolations = FormatterSuppressionRule.violations(files)

            files.shouldNotBeEmpty()
            ruleViolations.shouldBeEmpty()
        }
    }

    private fun versionedFiles(): Map<String, String> {
        val root = File(Konsist.projectRootPath)

        return VersionedFiles.paths(root).associateWith { File(root, it).readText() }
    }
}
