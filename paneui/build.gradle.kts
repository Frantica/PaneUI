plugins {
    id("paneui.library")
    id("paneui.publish")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":paneui-tokens"))
            api(project(":paneui-motion"))
            api(project(":paneui-glass"))
            implementation(libs.compose.runtime)
            implementation(libs.navigationevent.compose)
            api(libs.kotlinx.datetime)
            api(libs.compose.foundation)
        }
    }
}
