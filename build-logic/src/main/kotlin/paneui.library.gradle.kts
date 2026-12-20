// Every multiplatform module applies this: Android + iOS targets, Compose, explicit public API.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

group = providers.gradleProperty("GROUP").get()
version = providers.gradleProperty("VERSION_NAME").get()

val versions = extensions.getByType<VersionCatalogsExtension>().named("libs")
fun sdk(name: String) = versions.findVersion(name).get().requiredVersion.toInt()

kotlin {
    explicitApi()

    android {
        // :paneui-tokens -> io.github.frantica.paneui.tokens, :catalog:shared -> ...paneui.catalog.shared
        val suffix = path.trim(':').replace(':', '.').replace('-', '.').removePrefix("paneui").trim('.')
        namespace = listOf("io.github.frantica.paneui", suffix).filter { it.isNotEmpty() }.joinToString(".")
        compileSdk = sdk("compileSdk")
        minSdk = sdk("minSdk")
        compilerOptions { jvmTarget.set(JvmTarget.JVM_11) }
        withHostTest {}
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}
