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

// The components website in docs/: GalleryTest draws every component alone, in both themes, and
// writes the pages around the pictures. `./gradlew gallery` redraws it all; see docs/README.md.
val galleryOnly = providers.gradleProperty("galleryOnly").getOrElse("")
// -PgalleryOnly=button,menu draws only those, into build/gallery-only, to check a change quickly.
val galleryOut = layout.buildDirectory.dir(if (galleryOnly.isEmpty()) "gallery" else "gallery-only")
val docs = rootProject.layout.projectDirectory.dir("docs")

android.testOptions.unitTests {
    isIncludeAndroidResources = true
    all {
        it.systemProperty("robolectric.graphicsMode", "NATIVE")
        it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
        it.systemProperty("java.awt.headless", "true")
        // Delays that have no clock of their own (long press, press feedback, timeouts) use the main
        // looper, whose clock only the tests move, so every run draws the same frames.
        it.systemProperty("kotlinx.coroutines.main.delay", "true")
        it.maxHeapSize = "2g"
        // Only the debug tests draw; the release ones skip the gallery.
        if (it.name == "testDebugUnitTest") {
            it.systemProperty("gallery.out", galleryOut.get().asFile.path)
            it.systemProperty("gallery.only", galleryOnly)
            it.systemProperty("gallery.sources", rootProject.file("paneui/src/commonMain/kotlin").path)
            it.systemProperty("gallery.principles", docs.file("principles.md").asFile.path)
            it.inputs.dir(rootProject.file("paneui/src/commonMain/kotlin"))
            it.inputs.file(docs.file("principles.md"))
            it.outputs.dir(galleryOut)
            // Starts empty, so pictures of renamed or removed shots don't linger.
            val outDir = galleryOut.get().asFile
            it.doFirst { outDir.deleteRecursively() }
        }
    }
}

val galleryPictures = tasks.register<Sync>("galleryPictures") {
    dependsOn("testDebugUnitTest")
    from(galleryOut.map { it.dir("gallery") })
    into(docs.dir("gallery"))
}

val galleryPages = tasks.register<Sync>("galleryPages") {
    dependsOn("testDebugUnitTest")
    from(galleryOut.map { it.dir("site/components") })
    into(docs.dir("components"))
}

tasks.register<Copy>("gallery") {
    group = "documentation"
    description = "Draws every component and writes the components website into docs/."
    dependsOn(galleryPictures, galleryPages)
    if (galleryOnly.isNotEmpty()) throw GradleException("Run gallery without -PgalleryOnly, so docs/ gets every component.")
    from(galleryOut.map { it.dir("site") }) { include("*.html", "tokens.css", "social.png", "sitemap.xml") }
    into(docs)
}

dependencies {
    testImplementation(libs.robolectric)
    testImplementation(libs.junit)
}
