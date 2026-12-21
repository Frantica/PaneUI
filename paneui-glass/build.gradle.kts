plugins { id("paneui.library") }

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":paneui-tokens"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
        }
    }
}
