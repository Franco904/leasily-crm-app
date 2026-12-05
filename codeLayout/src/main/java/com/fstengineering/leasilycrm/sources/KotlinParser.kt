package com.fstengineering.leasilycrm.sources

import org.jetbrains.kotlin.cli.common.messages.MessageCollector
import org.jetbrains.kotlin.cli.jvm.compiler.EnvironmentConfigFiles
import org.jetbrains.kotlin.cli.jvm.compiler.KotlinCoreEnvironment
import org.jetbrains.kotlin.com.intellij.openapi.util.Disposer
import org.jetbrains.kotlin.config.CommonConfigurationKeys
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtPsiFactory

/** Árvore sintática de um fonte Kotlin, sem resolver tipos nem compilar o projeto dele. */
object KotlinParser {
    // O ambiente do compilador leva segundos para subir e vive até o fim do processo
    private val factory by lazy {
        val configuration = CompilerConfiguration().apply {
            put(CommonConfigurationKeys.MESSAGE_COLLECTOR_KEY, MessageCollector.NONE)
        }
        val environment = KotlinCoreEnvironment.createForProduction(
            Disposer.newDisposable(),
            configuration,
            EnvironmentConfigFiles.JVM_CONFIG_FILES,
        )

        KtPsiFactory(environment.project, markGenerated = false)
    }

    /** O [fileName] decide a gramática: o terminado em `.kts` é lido como script. */
    fun parse(source: String, fileName: String = "Source.kt"): KtFile =
        factory.createFile(fileName, source)
}
