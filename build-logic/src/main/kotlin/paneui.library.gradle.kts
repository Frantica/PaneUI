// Every multiplatform module applies this: Android + iOS targets, Compose, explicit public API.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.targets.wasm.binaryen.BinaryenEnvSpec
import org.jetbrains.kotlin.gradle.targets.wasm.binaryen.BinaryenPlugin

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
    // Gives each module a lint task; its settings are under kotlin.android.lint below.
    id("com.android.lint")
}

group = providers.gradleProperty("GROUP").get()
version = providers.gradleProperty("VERSION_NAME").get()

val versions = extensions.getByType<VersionCatalogsExtension>().named("libs")
fun sdk(name: String) = versions.findVersion(name).get().requiredVersion.toInt()

kotlin {
    explicitApi()

    // The public API is kept in each module's api/ folder. `checkKotlinAbi` (part of `check`) fails
    // when it changes; run `updateKotlinAbi` to accept a change on purpose. The demo has no API to keep.
    if (!path.startsWith(":catalog")) {
        @OptIn(ExperimentalAbiValidation::class)
        abiValidation {}
        // The library's modules share some internals with each other. The demo doesn't opt in, so it
        // proves the public API is enough to build an app.
        compilerOptions { optIn.add("io.github.frantica.paneui.tokens.PaneInternalApi") }
    }

    android {
        // :paneui-tokens -> io.github.frantica.paneui.tokens, :catalog:shared -> ...paneui.catalog.shared
        val suffix = path.trim(':').replace(':', '.').replace('-', '.').removePrefix("paneui").trim('.')
        namespace = listOf("io.github.frantica.paneui", suffix).filter { it.isNotEmpty() }.joinToString(".")
        compileSdk = sdk("compileSdk")
        minSdk = sdk("minSdk")
        compilerOptions { jvmTarget.set(JvmTarget.JVM_11) }
        withHostTest {}
        lint {
            // A warning is either fixed or turned off here with a reason, so a clean run stays clean.
            warningsAsErrors = true
            abortOnError = true
            checkDependencies = false
            // Versions are pinned on purpose (see gradle/libs.versions.toml): AGP waits for Android Studio,
            // Compose 1.13 would force compileSdk 37.1 on every app. Raising them is a decision, not a lint fix.
            disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
        }
    }

    iosArm64()
    iosSimulatorArm64()
    // The website runs the demo in the browser. Only its build (-Ppaneui.web) adds the web target, so
    // the published library, its ABI dump and everyday builds stay Android and iOS.
    if (providers.gradleProperty("paneui.web").isPresent) {
        @OptIn(ExperimentalWasmDsl::class)
        wasmJs { browser() }
        // settings.gradle.kts declares where Binaryen comes from; projects may not add repositories.
        @OptIn(ExperimentalWasmDsl::class)
        plugins.withType<BinaryenPlugin> { afterEvaluate { the<BinaryenEnvSpec>().downloadBaseUrl.set(null as String?) } }
    }

    sourceSets {
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}

