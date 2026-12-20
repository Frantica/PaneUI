// The Android demo app.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val versions = extensions.getByType<VersionCatalogsExtension>().named("libs")
fun sdk(name: String) = versions.findVersion(name).get().requiredVersion.toInt()

android {
    compileSdk = sdk("compileSdk")
    defaultConfig {
        minSdk = sdk("minSdk")
        targetSdk = sdk("compileSdk")
    }
    buildFeatures { compose = true }
}
