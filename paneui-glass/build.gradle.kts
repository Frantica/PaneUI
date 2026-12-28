plugins {
    id("paneui.library")
    id("paneui.publish")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":paneui-tokens"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
        }
    }
}
