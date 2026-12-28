// Each library module applies this after paneui.library, so it can be published to Maven Central.
// The demo never applies it.
//
// Credentials and the signing key never live in the repo. They come from ~/.gradle/gradle.properties
// or, on CI, from environment variables (ORG_GRADLE_PROJECT_<name>):
//   mavenCentralUsername, mavenCentralPassword   the token from central.sonatype.com
//   signingInMemoryKey, signingInMemoryKeyPassword   the armored GPG secret key and its passphrase
plugins {
    id("com.vanniktech.maven.publish")
}

/** What each module is, as Maven Central shows it. */
val about = mapOf(
    "paneui" to "Compose Multiplatform components for Android and iOS, in Matte and Glass.",
    "paneui-tokens" to "PaneUI's design tokens: colours, type, spacing, radii and shapes.",
    "paneui-motion" to "PaneUI's motion: springs, durations and reduced motion.",
    "paneui-glass" to "PaneUI's glass surfaces, drawn in the best tier each device can afford.",
)

mavenPublishing {
    publishToMavenCentral()
    // Group and version come from GROUP and VERSION_NAME in gradle.properties; the artifact is the
    // module name. Local trial publishes work without a key; a release to Central must be signed.
    if (providers.gradleProperty("signingInMemoryKey").isPresent) signAllPublications()

    pom {
        name.set(if (project.name == "paneui") "PaneUI" else "PaneUI " + project.name.removePrefix("paneui-").replaceFirstChar { it.uppercase() })
        description.set(about.getValue(project.name))
        inceptionYear.set("2026")
        url.set("https://github.com/Frantica/PaneUI")
        licenses {
            license {
                name.set("The Apache License, Version 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("Frantica")
                name.set("Frantica")
                url.set("https://github.com/Frantica")
            }
        }
        scm {
            url.set("https://github.com/Frantica/PaneUI")
            connection.set("scm:git:git://github.com/Frantica/PaneUI.git")
            developerConnection.set("scm:git:ssh://git@github.com/Frantica/PaneUI.git")
        }
    }
}
