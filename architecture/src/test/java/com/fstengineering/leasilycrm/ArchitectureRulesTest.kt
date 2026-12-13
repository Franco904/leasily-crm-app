package com.fstengineering.leasilycrm

import com.fstengineering.leasilycrm.parsers.Glossary
import com.fstengineering.leasilycrm.parsers.ReadmeModules
import com.fstengineering.leasilycrm.rules.allTests.TestApisRule
import com.fstengineering.leasilycrm.rules.allTests.TestDeclarationsRule
import com.fstengineering.leasilycrm.rules.allTests.TestFileRule
import com.fstengineering.leasilycrm.rules.allTests.TestImportsRule
import com.fstengineering.leasilycrm.rules.allTests.TestMocksRule
import com.fstengineering.leasilycrm.rules.allTests.TestNamesRule
import com.fstengineering.leasilycrm.rules.allTests.TestSuppressionRule
import com.fstengineering.leasilycrm.rules.application.ApplicationInvariantRule
import com.fstengineering.leasilycrm.rules.application.ApplicationModelsRule
import com.fstengineering.leasilycrm.rules.application.UseCaseRule
import com.fstengineering.leasilycrm.rules.codeLayout.FormatterSuppressionRule
import com.fstengineering.leasilycrm.rules.comments.CommentedCodeRule
import com.fstengineering.leasilycrm.rules.comments.DeclarationCommentRule
import com.fstengineering.leasilycrm.rules.comments.HiddenKDocRule
import com.fstengineering.leasilycrm.rules.comments.IssueNumberRule
import com.fstengineering.leasilycrm.rules.comments.MaskingKDocRule
import com.fstengineering.leasilycrm.rules.comments.TodoRule
import com.fstengineering.leasilycrm.rules.crossCutting.BaseErrorRule
import com.fstengineering.leasilycrm.rules.crossCutting.ClockRule
import com.fstengineering.leasilycrm.rules.crossCutting.CoroutineContextRule
import com.fstengineering.leasilycrm.rules.crossCutting.CrashRule
import com.fstengineering.leasilycrm.rules.crossCutting.DomainErrorRule
import com.fstengineering.leasilycrm.rules.crossCutting.ExceptionCatchRule
import com.fstengineering.leasilycrm.rules.crossCutting.ExceptionLoggerRule
import com.fstengineering.leasilycrm.rules.crossCutting.InstantiationRule
import com.fstengineering.leasilycrm.rules.crossCutting.LayerImportRule
import com.fstengineering.leasilycrm.rules.crossCutting.LibraryImportRule
import com.fstengineering.leasilycrm.rules.crossCutting.MapperRule
import com.fstengineering.leasilycrm.rules.crossCutting.ModelInstantiationRule
import com.fstengineering.leasilycrm.rules.crossCutting.ModelPackageRule
import com.fstengineering.leasilycrm.rules.domain.DomainIsolationRule
import com.fstengineering.leasilycrm.rules.domain.DomainModelRule
import com.fstengineering.leasilycrm.rules.domain.DomainServiceRule
import com.fstengineering.leasilycrm.rules.errorHandling.DebugLogRule
import com.fstengineering.leasilycrm.rules.errorHandling.ErrorWhenRule
import com.fstengineering.leasilycrm.rules.errorHandling.GenericCatchRule
import com.fstengineering.leasilycrm.rules.errorHandling.UnrecoverableCatchRule
import com.fstengineering.leasilycrm.rules.infra.DataSourceRule
import com.fstengineering.leasilycrm.rules.infra.EntityPackageRule
import com.fstengineering.leasilycrm.rules.infra.InfraNamingRule
import com.fstengineering.leasilycrm.rules.instrumentedTests.InstrumentedTestApisRule
import com.fstengineering.leasilycrm.rules.interfaceDesign.GlobalStateRule
import com.fstengineering.leasilycrm.rules.interfaceDesign.InterfaceRule
import com.fstengineering.leasilycrm.rules.interfaceDesign.PartialMockRule
import com.fstengineering.leasilycrm.rules.naming.AccentRule
import com.fstengineering.leasilycrm.rules.naming.ExtraWordRule
import com.fstengineering.leasilycrm.rules.naming.GlossaryVocabularyRule
import com.fstengineering.leasilycrm.rules.naming.PrepositionRule
import com.fstengineering.leasilycrm.rules.naming.QualifiedNameRule
import com.fstengineering.leasilycrm.rules.naming.SingleLetterNameRule
import com.fstengineering.leasilycrm.rules.presentation.ComposableRule
import com.fstengineering.leasilycrm.rules.presentation.InternalVisibilityRule
import com.fstengineering.leasilycrm.rules.presentation.ManifestRule
import com.fstengineering.leasilycrm.rules.presentation.ModifierRule
import com.fstengineering.leasilycrm.rules.presentation.ParcelableRule
import com.fstengineering.leasilycrm.rules.presentation.PresentationModelsRule
import com.fstengineering.leasilycrm.rules.presentation.ThemeTokenRule
import com.fstengineering.leasilycrm.rules.presentation.UiEventRule
import com.fstengineering.leasilycrm.rules.presentation.UiScopeRule
import com.fstengineering.leasilycrm.rules.presentation.ViewModelBaseRule
import com.fstengineering.leasilycrm.rules.presentation.ViewModelContractRule
import com.fstengineering.leasilycrm.rules.presentation.ViewModelStateRule
import com.fstengineering.leasilycrm.rules.projectStructure.CompositionRootRule
import com.fstengineering.leasilycrm.rules.projectStructure.ContextBoundaryRule
import com.fstengineering.leasilycrm.rules.projectStructure.ModulePackagesRule
import com.fstengineering.leasilycrm.rules.projectStructure.ScriptLocationRule
import com.fstengineering.leasilycrm.rules.unitTests.UnitTestApisRule
import com.fstengineering.leasilycrm.rules.unitTests.UnitTestDaoRule
import com.fstengineering.leasilycrm.rules.unitTests.UnitTestGroupsRule
import com.fstengineering.leasilycrm.rules.unitTests.UnitTestImportsRule
import com.fstengineering.leasilycrm.rules.unitTests.UnitTestMissingGroupsRule
import com.fstengineering.leasilycrm.rules.viewModelTests.UnitTestViewModelRule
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
    @DisplayName("Padrões comuns de teste")
    inner class CommonTestStandardTests {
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
    @DisplayName("Testes unitários")
    inner class UnitTestStandardTests {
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
    @DisplayName("Testes instrumentados")
    inner class InstrumentedTestStandardTests {
        @Test
        fun `Deve manter os testes instrumentados nas APIs do seu nível quando o código de teste evolui`() {
            val ruleViolations = InstrumentedTestApisRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("Testes de ViewModel")
    inner class ViewModelTestStandardTests {
        @Test
        fun `Deve anotar os testes de tela com o dispatcher de teste quando o código de teste evolui`() {
            val ruleViolations = UnitTestViewModelRule.violations(Konsist.scopeFromProject())

            ruleViolations.shouldBeEmpty()
        }
    }

    @Nested
    @DisplayName("Apresentação")
    inner class PresentationStandardTests {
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
        fun `Deve manter o estilo de texto e a cor da UI nos tokens do tema quando o código evolui`() {
            val ruleViolations = ThemeTokenRule.violations(Konsist.scopeFromProject())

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
    @DisplayName("Aplicação")
    inner class ApplicationStandardTests {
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
    @DisplayName("Domínio")
    inner class DomainStandardTests {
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
    @DisplayName("Infra")
    inner class InfraStandardTests {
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
    @DisplayName("Design de interfaces")
    inner class InterfaceDesignStandardTests {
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
    @DisplayName("Tratamento de erros")
    inner class ErrorHandlingStandardTests {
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
    @DisplayName("Comentários")
    inner class CommentsStandardTests {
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
    @DisplayName("Nomes")
    inner class NamingStandardTests {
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
    @DisplayName("Layout de código")
    inner class CodeLayoutStandardTests {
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
