group = "app.riiced"

patches {
    about {
        name = "Riiced Patches"
        description = "Hill Climb Racing and Blockit patches"
        source = "https://github.com/riiced/Riiced-Morphe-Patches"
        author = "riiced"
        contact = "https://github.com/riiced/Riiced-Morphe-Patches/issues"
        website = "https://github.com/riiced/Riiced-Morphe-Patches"
        license = "GPLv3"
    }
}

dependencies {
    // Used by JsonGenerator.
    implementation(libs.gson)
    implementation(libs.morphe.patches.library)
}

tasks {
    register<JavaExec>("generatePatchesList") {
        description = "Build patch with patch list"

        dependsOn("buildAndroid")

        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("app.morphe.util.PatchListGeneratorKt")
    }

    publish {
        dependsOn("generatePatchesList")
    }
}

kotlin {
    compilerOptions {
        freeCompilerArgs = listOf("-Xcontext-parameters")
    }
}
