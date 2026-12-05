import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

android {
    namespace = "com.fstengineering.leasilycrm"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.fstengineering.leasilycrm"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "0.0.1"

        testInstrumentationRunner = "com.fstengineering.leasilycrm.testUtils.IntegrationTestRunner"
        testInstrumentationRunnerArguments.putAll(
            mapOf(
                "clearPackageData" to "true" // Revoke permissions and clear app state after each instrumented test
            )
        )

        buildConfigField("String", "REMOTE_API_URL", project.property("REMOTE_API_URL") as String)
        buildConfigField("String", "CLIENT_ID", project.property("CLIENT_ID") as String)
        buildConfigField(
            "String",
            "SESSION_COOKIE_NAME",
            project.property("SESSION_COOKIE_NAME") as String,
        )
        buildConfigField("boolean", "SKIP_AUTH", project.property("SKIP_AUTH") as String)
        buildConfigField(
            "int",
            "CONTRACT_VERSION",
            project.property("CONTRACT_VERSION") as String,
        )
    }

    signingConfigs {
        create("release") {
            storeFile = file(project.property("KEYSTORE_FILE") as String)
            storePassword = project.property("KEYSTORE_PASSWORD") as String
            keyAlias = project.property("KEY_ALIAS") as String
            keyPassword = project.property("KEYSTORE_PASSWORD") as String
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")

            isMinifyEnabled = false
            isShrinkResources = false

            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    flavorDimensions += "env"

    productFlavors {
        create("dev") {
            dimension = "env"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
        create("prod") {
            dimension = "env"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    composeCompiler {
        reportsDestination = layout.buildDirectory.dir("compose_compiler")
        metricsDestination = layout.buildDirectory.dir("compose_compiler")
    }

    room {
        schemaDirectory("$projectDir/schemas")
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

tasks.withType<Test> {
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
    // Kotlin
    implementation(libs.kotlin.collections.immutable)

    // Android Core
    implementation(libs.androidx.core.ktx)

    // Lifecycle
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Jetpack Compose
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))

    // UI
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)

    // Charts
    implementation(libs.compose.charts)

    // Material Design
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)

    // Coil (Image loading)
    implementation(libs.coil.compose)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // Koin (DI)
    implementation(project.dependencies.platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.compose)
    implementation(libs.koin.workmanager)

    // DataStore (Preferences file)
    implementation(libs.androidx.datastore)

    // Room database
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.room.ktx)

    // HTTP Client
    implementation(libs.ktor.core)
    implementation(libs.ktor.engine)
    implementation(libs.ktor.content.negotiation)
    implementation(libs.ktor.serialization)
    implementation(libs.ktor.logging)

    // Auth
    implementation(libs.credentials.core)
    implementation(libs.credentials.play.services.auth)
    implementation(libs.google.identity)

    // Serialization
    implementation(libs.kotlin.serialization.json)

    // Background work
    implementation(libs.workmanager.runtime)

    // Testing
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(project.dependencies.platform(libs.koin.bom))
    androidTestImplementation(libs.koin.test.junit4)
    androidTestImplementation(libs.kluent.android)
    androidTestImplementation(libs.turbine)

    testImplementation(libs.junit5.engine)
    testRuntimeOnly(libs.junit5.launcher)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kluent)
    testImplementation(libs.konsist)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.ktor.mock)

    // Other
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

// O Konsist declara uma kotlin-stdlib mais nova que o compilador do projeto, e o compilador a rejeita
// no classpath de teste. O pin deixa o compilador embutido do Konsist rodando sobre a stdlib do
// projeto: uma regra que use API nova da stdlib pode falhar em runtime com NoSuchMethodError.
// Remover o pin quando o Kotlin do projeto alcançar o do Konsist.
configurations.matching {
    it.name.endsWith("UnitTestCompileClasspath") || it.name.endsWith("UnitTestRuntimeClasspath")
}.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin" && requested.name.startsWith("kotlin-stdlib")) {
            useVersion(libs.versions.kotlin.get())
            because("O compilador do projeto rejeita a stdlib que o Konsist declara")
        }
    }
}
