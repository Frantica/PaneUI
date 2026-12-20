plugins { id("paneui.library") }

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":paneui"))
            implementation(libs.compose.runtime)
        }
    }
}
