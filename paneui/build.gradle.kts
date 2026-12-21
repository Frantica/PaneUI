plugins { id("paneui.library") }

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":paneui-tokens"))
            api(project(":paneui-motion"))
            api(project(":paneui-glass"))
            implementation(libs.compose.runtime)
            api(libs.compose.foundation)
        }
    }
}
