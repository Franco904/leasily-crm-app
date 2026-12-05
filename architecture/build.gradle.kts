import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

tasks.test {
    useJUnitPlatform()

    // Há regra que avalia o caminho de todo arquivo, de qualquer tipo
    inputs.property(
        "versionedPaths",
        providers.exec {
            workingDir = rootProject.projectDir
            commandLine("git", "ls-files", "--cached", "--others", "--exclude-standard")
        }.standardOutput.asText,
    )

    // Os testes de arquitetura leem o repositório fora do classpath: sem a entrada declarada, mudar
    // só um desses arquivos deixaria a task UP-TO-DATE
    inputs.files(
        rootProject.fileTree(rootProject.projectDir) {
            include("**/*.kt", "**/*.kts", "**/*.py", "**/*.sh", "**/*.sql", "**/*.yml", "**/*.yaml")
            include("**/Makefile", "**/*.xml", "scripts/githooks/*")
            include("**/*.properties", "**/*.toml", "**/*.pro", "**/*.bat", "**/gradlew")
            include(".editorconfig", ".git-blame-ignore-revs")
            include("README.md", "GLOSSARY.md")

            exclude("**/build/**", ".claude/worktrees/**", ".gradle/**", ".kotlin/**", ".idea/**")
            exclude("handoffs/**", "prototypes/**", "qa/**")
        },
        // O `fileTree` do Gradle descarta o `.gitignore` por padrão
        rootProject.files(
            ".gitignore",
            "app/.gitignore",
            "architecture/.gitignore",
            "codeLayout/.gitignore",
        ),
    ).withPropertyName("architectureSources").withPathSensitivity(PathSensitivity.RELATIVE)
}

dependencies {
    testImplementation(libs.junit5.engine)
    testRuntimeOnly(libs.junit5.launcher)
    testImplementation(libs.kluent)
    testImplementation(libs.konsist)
    testImplementation(project(":codeLayout"))
    // O Konsist traz um compilador mais novo, com o qual o `KotlinParser` não sobe
    testImplementation(libs.kotlin.compiler) { version { strictly(libs.versions.kotlin.get()) } }
}
