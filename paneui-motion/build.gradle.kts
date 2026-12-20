plugins { id("paneui.library") }

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            api(libs.compose.animation.core)
        }
    }
}
