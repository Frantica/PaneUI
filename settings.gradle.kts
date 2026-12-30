pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // The web build (-Ppaneui.web) shrinks the demo with Binaryen, fetched from its GitHub releases.
        if (providers.gradleProperty("paneui.web").isPresent) {
            ivy("https://github.com/WebAssembly/binaryen/releases/download") {
                name = "Binaryen"
                patternLayout { artifact("version_[revision]/binaryen-version_[revision]-[classifier].[ext]") }
                metadataSources { artifact() }
                content { includeModule("com.github.webassembly", "binaryen") }
            }
        }
    }
}

rootProject.name = "PaneUI"

include(":paneui-tokens", ":paneui-motion", ":paneui-glass", ":paneui")
include(":catalog:shared", ":catalog:android")
