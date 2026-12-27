plugins { id("paneui.app") }

android {
    namespace = "io.github.frantica.paneui.catalog.android"
    defaultConfig {
        applicationId = "io.github.frantica.paneui.catalog"
        versionCode = 1
        versionName = "0.1.0"
    }
    buildTypes {
        release {
            // Speed is only worth measuring in a release build, so let it install without a real key.
            signingConfig = signingConfigs.getByName("debug")
            // Shrunk as apps ship, so the demo proves PaneUI needs no keep rules of its own.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
}

dependencies {
    implementation(project(":catalog:shared"))
    implementation(libs.androidx.activity.compose)
}
