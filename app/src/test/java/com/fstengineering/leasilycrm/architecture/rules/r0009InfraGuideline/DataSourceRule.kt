package com.fstengineering.leasilycrm.architecture.rules.r0009InfraGuideline

import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.fstengineering.leasilycrm.architecture.sources.ExpressionBody
import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration

object DataSourceRule {
    private val roomAnnotations =
        listOf("Query", "Insert", "Update", "Upsert", "Delete", "RawQuery", "Transaction")
    private val queryLiteral = Regex("""@Query\s*\(\s*(?:value\s*=\s*)?"+([\s\S]*)""")
    private val sqlComments = Regex("""^(?:\s*(?:--[^\n]*\n|/\*[\s\S]*?\*/))*\s*""")
    private val writeVerb =
        Regex("""^(?:UPDATE|DELETE|INSERT|REPLACE)\b""", RegexOption.IGNORE_CASE)
    private val commonTableExpression = Regex("""^WITH\b""", RegexOption.IGNORE_CASE)
    private val writeAfterWith = Regex("""\b(?:UPDATE|DELETE|INSERT)\b""", RegexOption.IGNORE_CASE)
    private val flowType = Regex("""(?:[\w.]+\.)?Flow<[\s\S]*""")
    private val storageType = Regex("""\w(?:Orm|Projection)\b""")
    private val readName = Regex("""(?:get|watch)(?:[A-Z]\w*)?""")
    private val contextSwitch = Regex("""\b(?:withContext|flowOn|Dispatchers)\b""")
    private val otherTechnologies = listOf(
        "androidx.datastore.",
        "io.ktor.",
        "java.io.",
        "android.provider.",
        "android.security.",
        "javax.crypto.",
    )

    /**
     * Avalia o DataSource, que é a `@Dao abstract class`, e o pacote `infra/dataSources`. Público é
     * tudo que não é `private` nem `protected`, inclusive no `companion object`:
     *
     * - o método com anotação Room deve ser `protected`;
     * - o `@Transaction` sem `@Query` deve ser `protected open suspend`;
     * - a `@Query` de leitura deve ter nome `select*`, ou `observe*` se devolve `Flow`; é de
     *   escrita só se o próprio texto literal começa pelo verbo de escrita (ou por `WITH`, com o
     *   verbo adiante), e a que começa por constante conta como leitura;
     * - não deve haver propriedade pública;
     * - a função pública deve ser `suspend` ou devolver `Flow`;
     * - a função pública com corpo de expressão deve declarar o tipo de retorno;
     * - a assinatura pública não deve citar `*Orm` nem `*Projection`;
     * - a leitura pública do `*ReadDataSource` deve começar por `get` ou `watch`;
     * - a classe não deve trocar de contexto;
     * - o pacote `infra/dataSources` não deve importar outra tecnologia.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { file ->
            val dataSources = file.classes(includeNested = true)
                .filter { it.hasAnnotationWithName("Dao") }

            importViolations(file) + dataSources.flatMap { classViolations(file, it) }
        }
        .sorted()

    private fun importViolations(file: KoFileDeclaration): List<String> {
        val isDataSources = ProductionSources.segmentsBelowRoot(file)
            .windowed(2)
            .any { it == listOf("infra", "dataSources") }
        if (!isDataSources) return emptyList()

        return file.imports
            .map { it.name }
            .filter { name -> otherTechnologies.any { name.startsWith(it) } }
            .map { violation(file, "`infra/dataSources` é só Room, sem importar `$it`") }
    }

    private fun classViolations(
        file: KoFileDeclaration,
        dataSource: KoClassDeclaration,
    ): List<String> {
        val contextSwitches = contextSwitch.findAll(ExecutableCode.of(dataSource.text))
            .map { violation(file, "o Room já é main-safe, sem `${it.value}`") }
            .distinct()
            .toList()
        val companions = dataSource.objects(includeNested = false)
        val properties = dataSource.properties(includeNested = false) +
            companions.flatMap { it.properties(includeNested = false) }
        val exposed = properties
            .filter { !it.hasPrivateModifier && !it.hasProtectedModifier }
            .map { violation(file, "`${it.name}` é propriedade e deve ser `private`") }
        val functions = dataSource.functions(includeNested = false, includeLocal = false) +
            companions.flatMap { it.functions(includeNested = false, includeLocal = false) }
        val isRead = dataSource.name.endsWith("ReadDataSource")

        return contextSwitches + exposed + functions.flatMap { function ->
            val reasons = roomViolations(function) + publicViolations(function, isRead)

            reasons.map { violation(file, "`${function.name}` $it") }
        }
    }

    private fun roomViolations(function: KoFunctionDeclaration): List<String> {
        if (!isRoom(function)) return emptyList()

        val isQuery = function.hasAnnotationWithName("Query")
        val isTransactionBody = function.hasAnnotationWithName("Transaction") && !isQuery
        val isOpenSuspend = function.hasProtectedModifier && function.hasOpenModifier &&
            function.hasSuspendModifier

        return listOfNotNull(
            "tem anotação Room e deve ser `protected`".takeIf { !function.hasProtectedModifier },
            "é `@Transaction` e deve ser `protected open suspend`"
                .takeIf { isTransactionBody && !isOpenSuspend },
            queryViolation(function).takeIf { isQuery && !isWrite(function.text) },
        )
    }

    private fun queryViolation(function: KoFunctionDeclaration): String? {
        val verb = if (returnsFlow(function)) "observe" else "select"
        val isNamed = Regex("""$verb(?:[A-Z]\w*)?""").matches(function.name)

        return "é consulta e deve começar por `$verb`".takeIf { !isNamed }
    }

    private fun isWrite(declaration: String): Boolean {
        val literal = queryLiteral.find(declaration)?.groupValues?.get(1) ?: return false
        val sql = literal.replaceFirst(sqlComments, "")

        return writeVerb.containsMatchIn(sql) ||
            (commonTableExpression.containsMatchIn(sql) && writeAfterWith.containsMatchIn(sql))
    }

    private fun publicViolations(
        function: KoFunctionDeclaration,
        isRead: Boolean,
    ): List<String> {
        val isHidden = function.hasPrivateModifier || function.hasProtectedModifier
        if (isHidden || isRoom(function)) return emptyList()

        val signature = function.parameters.map { it.type.text } +
            listOfNotNull(function.returnType?.text, function.receiverType?.text)
        val hidesType = function.returnType == null && ExpressionBody.isIn(function)
        val isAsync = function.hasSuspendModifier || returnsFlow(function)

        return listOfNotNull(
            "deve declarar o tipo de retorno".takeIf { hidesType },
            "é público e deve ser `suspend` ou devolver `Flow`".takeIf { !isAsync && !hidesType },
            "não deve citar `*Orm` nem `*Projection` na assinatura"
                .takeIf { signature.any { storageType.containsMatchIn(it) } },
            "é leitura pública e deve começar por `get` ou `watch`"
                .takeIf { isRead && !readName.matches(function.name) },
        )
    }

    private fun isRoom(function: KoFunctionDeclaration) =
        roomAnnotations.any { function.hasAnnotationWithName(it) }

    private fun returnsFlow(function: KoFunctionDeclaration) =
        flowType.matches(function.returnType?.text.orEmpty())

    private fun violation(file: KoFileDeclaration, reason: String) =
        "${file.nameWithExtension}: $reason"
}
