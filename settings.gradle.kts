rootProject.name = "riiced-morphe-patches"

pluginManagement {
    val githubActor = providers.gradleProperty("gpr.user").orNull ?: System.getenv("GITHUB_ACTOR")
    val githubToken = providers.gradleProperty("gpr.key").orNull ?: System.getenv("GITHUB_TOKEN")

    if (githubActor.isNullOrBlank() || githubToken.isNullOrBlank()) {
        throw GradleException(
            "GitHub Packages credentials are missing. Set gpr.user and gpr.key, or GITHUB_ACTOR and GITHUB_TOKEN.",
        )
    }

    repositories {
        gradlePluginPortal()
        google()
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/MorpheApp/registry")
            credentials {
                username = githubActor
                password = githubToken
            }
        }
        maven { url = uri("https://jitpack.io") }
    }
}

plugins {
    id("app.morphe.patches") version "2.1.2"
}

configure<app.morphe.patches.gradle.SettingsExtension> {
    extensions {
        proguardFiles(rootProject.projectDir.resolve("extensions/proguard-rules.pro").toString())
    }
}

// Include every extension library and payload group under extensions/.
// This is required by the Chess.com and Blockit extension payloads.
val extensionsDirectory = rootDir.resolve("extensions")
val payloadBuildFile = rootDir.resolve("config/extension/payload.gradle.kts")

extensionsDirectory.listFiles().orEmpty().filter { it.isDirectory }.sortedBy { it.name }.forEach { module ->
    if (module.resolve("library.gradle.kts").isFile || module.resolve("build.gradle.kts").isFile) {
        include(":extensions:${module.name}")
    }
    module.listFiles().orEmpty().filter {
        it.resolve("classes.list").isFile || it.resolve("payload-options.gradle.kts").isFile
    }.sortedBy { it.name }.forEach { group ->
        val path = ":extensions:${module.name}:${group.name}"
        include(path)
        project(path).buildFileName = payloadBuildFile.relativeTo(group).invariantSeparatorsPath
    }
}
