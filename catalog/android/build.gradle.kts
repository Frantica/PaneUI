plugins { id("paneui.app") }

android {
    namespace = "io.github.frantica.paneui.catalog.android"
    defaultConfig {
        applicationId = "io.github.frantica.paneui.catalog"
        versionCode = 1
        versionName = "0.1.0"
    }
}

dependencies {
    implementation(project(":catalog:shared"))
    implementation(libs.androidx.activity.compose)
}
