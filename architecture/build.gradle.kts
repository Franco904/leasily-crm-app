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

    // Os testes de arquitetura leem o repositório fora do classpath: sem a entrada declarada, mudar
    // só um desses arquivos deixaria a task UP-TO-DATE
    inputs.files(
        rootProject.fileTree(rootProject.projectDir) {
            include("**/*.kt", "**/*.kts", "**/*.py", "**/*.sh", "**/*.sql", "**/*.yml", "**/*.yaml")
            include("**/Makefile", "**/AndroidManifest.xml", "scripts/githooks/*")
            include("README.md", "GLOSSARY.md")

            exclude("**/build/**", ".claude/worktrees/**", ".gradle/**", ".kotlin/**")
            exclude("handoffs/**", "prototypes/**", "qa/**")
        },
    ).withPropertyName("architectureSources").withPathSensitivity(PathSensitivity.RELATIVE)
}

dependencies {
    testImplementation(libs.junit5.engine)
    testRuntimeOnly(libs.junit5.launcher)
    testImplementation(libs.kluent)
    testImplementation(libs.konsist)
}
