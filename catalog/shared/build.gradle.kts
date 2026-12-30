plugins { id("paneui.library") }

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":paneui"))
            implementation(libs.compose.runtime)
        }
    }
}

// The live demo on the website: `./gradlew site` builds it with -Ppaneui.web.
if (providers.gradleProperty("paneui.web").isPresent) {
    kotlin {
        @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
        wasmJs {
            outputModuleName.set("catalog")
            binaries.executable()
        }
        sourceSets {
            wasmJsMain.dependencies { implementation(libs.compose.ui) }
        }
    }
}

// `./gradlew -Ppaneui.web :catalog:shared:liveDemo` builds the demo for the browser into docs/live:
// the app, Skia's runtime and js-joda, which kotlinx-datetime loads by name (web/, BSD licence).
if (providers.gradleProperty("paneui.web").isPresent) {
    tasks.register<Sync>("liveDemo") {
        group = "documentation"
        description = "Builds the demo for the browser into docs/live."
        dependsOn("compileProductionExecutableKotlinWasmJsOptimize", "processSkikoRuntimeForKWasm")
        from(layout.buildDirectory.dir("compileSync/wasmJs/main/productionExecutable/optimized")) { include("*.mjs", "*.wasm") }
        from(layout.buildDirectory.dir("compose/skiko-runtime-processed-wasmjs")) { include("skiko.mjs", "skiko.wasm") }
        from("web")
        into(rootProject.layout.projectDirectory.dir("docs/live"))
    }
}
