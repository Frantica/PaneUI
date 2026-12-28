plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(libs.plugin.agp)
    implementation(libs.plugin.kotlin)
    implementation(libs.plugin.compose.compiler)
    implementation(libs.plugin.compose)
    implementation(libs.plugin.maven.publish)
}
