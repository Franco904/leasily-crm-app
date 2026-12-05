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

// Reescreve os arquivos dados em --args, relativos à raiz do repositório
tasks.register<JavaExec>("fixCodeLayout") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("com.fstengineering.leasilycrm.MainKt")
    workingDir = rootProject.projectDir
}

tasks.test {
    useJUnitPlatform()

    // O teste do repositório lê arquivos fora do classpath: sem a entrada declarada, mudar só um
    // deles deixaria a task UP-TO-DATE
    inputs.files(
        rootProject.fileTree(rootProject.projectDir) {
            include("**/*.kt")

            exclude("**/build/**", ".claude/worktrees/**", ".gradle/**", ".kotlin/**")
            exclude("handoffs/**", "prototypes/**", "qa/**")
        },
    ).withPropertyName("kotlinSources").withPathSensitivity(PathSensitivity.RELATIVE)
}

dependencies {
    implementation(libs.kotlin.compiler)
    testImplementation(libs.junit5.engine)
    testRuntimeOnly(libs.junit5.launcher)
    testImplementation(libs.kluent)
}
