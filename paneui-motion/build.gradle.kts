plugins {
    id("paneui.library")
    id("paneui.publish")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            api(libs.compose.animation.core)
        }
    }
}
